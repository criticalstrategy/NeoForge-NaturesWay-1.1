package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment;
import net.criticalstrategy.natureswaymod.datagen.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;

import java.util.Set;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModBlockEvents {

    // --- Permission Tracking State ---
    public static class PermissionTracker {
        public static class State {
            public BlockPos targetPos;
            public int ticksGazed;
            public long grantedUntil;

            public State(BlockPos pos, int ticks, long until) {
                this.targetPos = pos;
                this.ticksGazed = ticks;
                this.grantedUntil = until;
            }
        }

        private static final java.util.Map<java.util.UUID, State> TRACKER = new java.util.HashMap<>();

        public static boolean hasPermission(Player player, BlockPos pos, long gameTime) {
            State s = TRACKER.get(player.getUUID());
            if (s != null && s.grantedUntil > gameTime) {
                if (s.targetPos == null || s.targetPos.distSqr(pos) <= 16) {
                    return true;
                }
            }
            return false;
        }

        public static void updatePlayerGaze(Player player, net.minecraft.server.level.ServerLevel level) {
            if (!player.isCrouching()) {
                TRACKER.remove(player.getUUID());
                return;
            }

            net.minecraft.world.phys.HitResult hit = player.pick(5.0D, 0.0F, false);
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                BlockPos hitPos = ((net.minecraft.world.phys.BlockHitResult) hit).getBlockPos();
                BlockState targetState = level.getBlockState(hitPos);

                if (targetState.getBlock() instanceof CropBlock || targetState.is(BlockTags.LOGS)
                        || targetState.is(BlockTags.SAPLINGS)) {
                    State current = TRACKER.get(player.getUUID());
                    long gameTime = level.getGameTime();

                    if (current != null && current.targetPos != null && current.targetPos.equals(hitPos)) {
                        current.ticksGazed += 10;
                        if (current.ticksGazed >= 30) { // 1.5 seconds of respectful pause
                            if (current.grantedUntil <= gameTime) {
                                current.grantedUntil = gameTime + 400L; // 20 seconds permission
                                level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                                        hitPos.getX() + 0.5, hitPos.getY() + 0.8, hitPos.getZ() + 0.5, 8, 0.3, 0.3, 0.3,
                                        0.02);
                                level.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW,
                                        hitPos.getX() + 0.5, hitPos.getY() + 0.8, hitPos.getZ() + 0.5, 6, 0.2, 0.2, 0.2,
                                        0.01);
                                level.playSound(null, hitPos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.2f);
                                player.sendSystemMessage(net.minecraft.network.chat.Component
                                        .literal("§aPermission granted. The harvest honors the covenant."));

                                net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(hitPos);
                                var harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                                if (harmony != null) {
                                    harmony.recordEvent("permissionAsked", gameTime, false, 24000);
                                    harmony.recordReciprocity(gameTime);
                                    chunk.markUnsaved();
                                }
                            }
                        }
                    } else {
                        TRACKER.put(player.getUUID(), new State(hitPos, 10, 0));
                    }
                } else {
                    TRACKER.remove(player.getUUID());
                }
            } else {
                TRACKER.remove(player.getUUID());
            }
        }
    }

    // --- Gentle Pinch Harvest Tracking State (10 seconds / 200 ticks hold) ---
    public static class CropHarvestTracker {
        public static class HarvestState {
            public final BlockPos targetPos;
            public int ticksHeld;
            public long lastInteractionTick;

            public HarvestState(BlockPos pos, int ticksHeld, long lastInteractionTick) {
                this.targetPos = pos;
                this.ticksHeld = ticksHeld;
                this.lastInteractionTick = lastInteractionTick;
            }
        }

        private static final java.util.Map<java.util.UUID, HarvestState> HARVEST_TRACKER = new java.util.HashMap<>();

        public static boolean isEligibleCrop(BlockState state) {
            Block block = state.getBlock();
            if (!(block instanceof CropBlock crop))
                return false;
            if (block instanceof net.minecraft.world.level.block.StemBlock
                    || block instanceof net.minecraft.world.level.block.AttachedStemBlock) {
                return false;
            }
            return crop.isMaxAge(state);
        }

        public static void registerInteraction(Player player, BlockPos pos, long gameTime) {
            HarvestState current = HARVEST_TRACKER.get(player.getUUID());
            if (current != null && current.targetPos.equals(pos)) {
                current.lastInteractionTick = gameTime;
            } else {
                HARVEST_TRACKER.put(player.getUUID(), new HarvestState(pos, 1, gameTime));
            }
        }

        public static void updatePlayerHarvest(net.minecraft.server.level.ServerPlayer player, net.minecraft.server.level.ServerLevel level) {
            HarvestState state = HARVEST_TRACKER.get(player.getUUID());
            if (state == null)
                return;

            long gameTime = level.getGameTime();
            if (gameTime - state.lastInteractionTick > 15 || !player.getMainHandItem().isEmpty()) {
                HARVEST_TRACKER.remove(player.getUUID());
                return;
            }

            net.minecraft.world.phys.HitResult hit = player.pick(5.5D, 0.0F, false);
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                    || !((net.minecraft.world.phys.BlockHitResult) hit).getBlockPos().equals(state.targetPos)) {
                HARVEST_TRACKER.remove(player.getUUID());
                return;
            }

            BlockState blockState = level.getBlockState(state.targetPos);
            if (!isEligibleCrop(blockState)) {
                HARVEST_TRACKER.remove(player.getUUID());
                return;
            }

            state.ticksHeld++;

            // Ambient gentle sparkle and sound during holding
            if (state.ticksHeld % 10 == 0) {
                level.sendParticles(player, net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, false, false,
                        state.targetPos.getX() + 0.5, state.targetPos.getY() + 0.5, state.targetPos.getZ() + 0.5,
                        2, 0.2, 0.2, 0.2, 0.01);
            }
            if (state.ticksHeld % 25 == 0) {
                level.playSound(null, state.targetPos, net.minecraft.sounds.SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.5f, 1.1f + (state.ticksHeld / 200f) * 0.4f);
            }

            // 10 seconds reached (200 ticks)
            if (state.ticksHeld >= 200) {
                performPinchHarvest(level, player, state.targetPos, blockState);
                HARVEST_TRACKER.remove(player.getUUID());
            }
        }

        public static void performPinchHarvest(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player, BlockPos pos, BlockState state) {
            if (!(state.getBlock() instanceof CropBlock crop))
                return;

            // 1. Reset crop age to 1 (leaving root crown intact to stimulate regrowth)
            BlockState regrowState = crop.getStateForAge(1);
            level.setBlockAndUpdate(pos, regrowState);

            // 2. Spawn gentle harvest drops
            java.util.List<ItemStack> drops = getPinchHarvestDrops(level, player, pos, state, crop);
            for (ItemStack drop : drops) {
                Block.popResource(level, pos, drop);
            }

            // 3. Soil vitality & rotation memory update (+1.0 Vitality reward for gentle harvest)
            BlockPos soilPos = pos.below();
            net.minecraft.world.level.chunk.LevelChunk soilChunk = level.getChunkAt(soilPos);
            ModSoilRotationAttachment soilAttachment = soilChunk.getData(ModDataAttachments.SOIL_ROTATION.get());
            if (soilAttachment != null) {
                ModSoilRotationAttachment.BlockSoilData soilData = soilAttachment.getBlockData(soilPos);
                if (soilData == null) {
                    soilData = new ModSoilRotationAttachment.BlockSoilData(true, "", 50f, "", 0);
                }
                soilData.setLastCropType(BuiltInRegistries.BLOCK.getKey(crop).toString());
                soilData.setVitality(Math.min(100f, soilData.getVitality() + 1.0f));
                soilAttachment.setBlockData(soilPos, soilData);
                soilChunk.markUnsaved();
            }

            // 4. Harmony reciprocity update
            net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pos);
            net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                    .getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null) {
                harmony.recordEvent("honorableHarvest", level.getGameTime(), false, 24000);
                harmony.recordReciprocity(level.getGameTime());
                chunk.markUnsaved();
            }

            // 5. Celebration particles & sounds
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                    pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.GLOW,
                    pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.01);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.3f);
            level.playSound(null, pos, net.minecraft.sounds.SoundEvents.CROP_PLANTED,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 0.9f);

            player.sendSystemMessage(net.minecraft.network.chat.Component
                    .literal("§aYou gently harvested the crop, leaving the root crown to regrow."));
        }

        private static java.util.List<ItemStack> getPinchHarvestDrops(net.minecraft.server.level.ServerLevel level, net.minecraft.server.level.ServerPlayer player, BlockPos pos, BlockState state, CropBlock crop) {
            java.util.List<ItemStack> drops = new java.util.ArrayList<>();
            Block block = state.getBlock();

            if (block == net.criticalstrategy.natureswaymod.block.ModBlocks.SWEETGRASS_CROP.get()) {
                drops.add(new ItemStack(net.criticalstrategy.natureswaymod.item.ModItems.SWEETGRASS.get(), 2 + level.getRandom().nextInt(2)));
                if (level.getRandom().nextFloat() < 0.5f) {
                    drops.add(new ItemStack(net.criticalstrategy.natureswaymod.item.ModItems.SWEETGRASS_SEEDS.get(), 1));
                }
            } else if (block == net.criticalstrategy.natureswaymod.block.ModBlocks.SOYBEAN_CROP.get()) {
                drops.add(new ItemStack(net.criticalstrategy.natureswaymod.item.ModItems.SOYBEAN.get(), 2 + level.getRandom().nextInt(3)));
            } else if (block == Blocks.WHEAT) {
                drops.add(new ItemStack(Items.WHEAT, 1 + level.getRandom().nextInt(2)));
                if (level.getRandom().nextFloat() < 0.6f) {
                    drops.add(new ItemStack(Items.WHEAT_SEEDS, 1 + level.getRandom().nextInt(2)));
                }
            } else if (block == Blocks.CARROTS) {
                drops.add(new ItemStack(Items.CARROT, 2 + level.getRandom().nextInt(3)));
            } else if (block == Blocks.POTATOES) {
                drops.add(new ItemStack(Items.POTATO, 2 + level.getRandom().nextInt(3)));
                if (level.getRandom().nextFloat() < 0.02f) {
                    drops.add(new ItemStack(Items.POISONOUS_POTATO, 1));
                }
            } else if (block == Blocks.BEETROOTS) {
                drops.add(new ItemStack(Items.BEETROOT, 1));
                if (level.getRandom().nextFloat() < 0.75f) {
                    drops.add(new ItemStack(Items.BEETROOT_SEEDS, 1 + level.getRandom().nextInt(2)));
                }
            } else if (block == Blocks.TORCHFLOWER_CROP) {
                drops.add(new ItemStack(Items.TORCHFLOWER, 1));
            } else {
                java.util.List<ItemStack> lootDrops = Block.getDrops(state, level, pos, null, player, player.getMainHandItem());
                if (!lootDrops.isEmpty()) {
                    drops.addAll(lootDrops);
                } else {
                    drops.add(new ItemStack(crop.asItem(), 1));
                }
            }

            // Sacred chunk blessing: bonus yield
            net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pos);
            net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                    .getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null && harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.SACRED) {
                if (level.getRandom().nextFloat() < 0.35f && !drops.isEmpty()) {
                    ItemStack bonus = drops.get(0).copy();
                    bonus.setCount(1);
                    drops.add(bonus);
                }
            }

            return drops;
        }
    }

    public static boolean isNitrogenFixer(Block block) {
        if (block == null)
            return false;
        if (block == net.criticalstrategy.natureswaymod.block.ModBlocks.SOYBEAN_CROP.get())
            return true;
        return block.defaultBlockState().is(ModTags.Blocks.NITROGEN_FIXERS);
    }

    public static boolean isNitrogenDepleter(Block block) {
        if (block == null)
            return false;
        if (block == Blocks.WHEAT || block == Blocks.CARROTS || block == Blocks.POTATOES
                || block == net.criticalstrategy.natureswaymod.block.ModBlocks.SWEETGRASS_CROP.get())
            return true;
        return block.defaultBlockState().is(ModTags.Blocks.NITROGEN_DEPLETERS);
    }

    public static Block getBlockFromString(String cropName) {
        if (cropName == null || cropName.isEmpty())
            return null;
        Identifier id = Identifier.tryParse(cropName);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id))
            return null;
        return BuiltInRegistries.BLOCK.getValue(id);
    }

    @SubscribeEvent
    public static void onCropPlant(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player))
            return;

        Level level = (Level) event.getLevel();
        if (level.isClientSide())
            return;

        BlockPos soilPos = event.getPos().below(); // tilled soil
        BlockState placed = event.getPlacedBlock();
        Block block = placed.getBlock();

        if (placed.is(BlockTags.SAPLINGS)) {
            net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(event.getPos());
            net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                    .getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null) {
                harmony.plantedTreePositions.add(event.getPos());
                harmony.recordEvent("reforested", level.getGameTime(), false, 168000);
                chunk.markUnsaved();
            }
        }

        if (!(block instanceof net.minecraft.world.level.block.CropBlock))
            return;

        // Ensure the supporting block is actual Farmland
        if (!level.getBlockState(soilPos).is(Blocks.FARMLAND))
            return;

        // Prevent re-evaluating crop rotation if an existing crop block was already present
        if (event.getBlockSnapshot() != null && event.getBlockSnapshot().getState().getBlock() instanceof CropBlock)
            return;

        // Get the soil rotation attachment
        net.minecraft.world.level.chunk.LevelChunk soilChunk = level.getChunkAt(soilPos);
        ModSoilRotationAttachment soil = soilChunk.getData(ModDataAttachments.SOIL_ROTATION.get());
        if (soil == null)
            return;

        // Get or create BlockSoilData for this soil
        ModSoilRotationAttachment.BlockSoilData data = soil.getBlockData(soilPos);
        if (data == null) {
            float initialVitality = 50f; // Default resting
            net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = soilChunk
                    .getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null) {
                initialVitality = switch (harmony.currentState) {
                    case SACRED -> 100f;
                    case FLOURISHING -> 80f;
                    case RESTING -> 50f;
                    case DISTURBED -> 30f;
                    case DEAD -> 10f;
                };
                harmony.recordEvent("soilDisturbed", level.getGameTime(), true, 24000);
                soilChunk.markUnsaved();
            }
            data = new ModSoilRotationAttachment.BlockSoilData(true, "", initialVitality, "", 0);
        }

        // Convert stored last crop string to Block
        Block lastBlock = getBlockFromString(data.getLastCropType());
        Block newBlock = block;

        boolean rotated = true; // first planting defaults to rotated

        if (lastBlock != null) {
            boolean lastDepleter = isNitrogenDepleter(lastBlock);
            boolean lastFixer = isNitrogenFixer(lastBlock);

            boolean newDepleter = isNitrogenDepleter(newBlock);
            boolean newFixer = isNitrogenFixer(newBlock);

            if (lastBlock == newBlock) {
                // Exact same crop planted consecutively -> monoculture!
                rotated = false;
            } else if ((lastFixer && newDepleter) || (lastDepleter && newFixer)) {
                // Perfect rotation between Nitrogen Fixer and Nitrogen Depleter
                rotated = true;
            } else if ((lastFixer && !newFixer) || (lastDepleter && !newDepleter)) {
                // Category changed
                rotated = true;
            } else if (!lastDepleter && !lastFixer && (newDepleter || newFixer)) {
                rotated = true;
            } else {
                // Both are depleters or both are fixers
                rotated = false;
            }
        }

        // Save updated info
        data.setRotated(rotated);
        if (!rotated) {
            data.setVitality(data.getVitality() - 3f); // Penalize over-harvesting / monoculture
        }
        data.setLastCropType(BuiltInRegistries.BLOCK.getKey(block).toString()); // store registry name
        soil.setBlockData(soilPos, data);
        soilChunk.markUnsaved();
        // Update Harmony
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(event.getPos());
        net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                .getData(ModDataAttachments.CHUNK_HARMONY.get());
        if (harmony != null) {
            harmony.recordEvent("planted", level.getGameTime(), false, 24000);
            if (rotated) {
                harmony.recordEvent("rotated", level.getGameTime(), false, 24000);
            }
            chunk.markUnsaved();
        }
    }

    @SubscribeEvent
    public static void onCropGrow(CropGrowEvent.Pre event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide())
            return;

        BlockPos cropPos = event.getPos();
        BlockPos soilPos = cropPos.below();

        // Return if soil isn't tracked
        net.minecraft.world.level.chunk.LevelChunk soilChunk = level.getChunkAt(soilPos);
        ModSoilRotationAttachment soilAttachment = soilChunk.getData(ModDataAttachments.SOIL_ROTATION.get());
        if (soilAttachment == null)
            return;

        ModSoilRotationAttachment.BlockSoilData data = soilAttachment.getBlockData(soilPos);
        if (data == null)
            return;

        // Check Harmony
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(cropPos);
        net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                .getData(net.criticalstrategy.natureswaymod.attachment.ModDataAttachments.CHUNK_HARMONY.get());

        if (harmony != null) {
            if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DEAD) {
                // Highly likely to fail growth in dead soil
                if (level.getRandom().nextFloat() < 0.8f) {
                    event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW);
                    return;
                }
            } else if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.SACRED
                    ||
                    harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.FLOURISHING) {
                // Sacred soil maintains moisture autonomously
                BlockState soilState = level.getBlockState(soilPos);
                if (soilState.is(Blocks.FARMLAND) && soilState
                        .hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.MOISTURE)) {
                    if (soilState.getValue(
                            net.minecraft.world.level.block.state.properties.BlockStateProperties.MOISTURE) < 7) {
                        level.setBlockAndUpdate(soilPos, soilState.setValue(
                                net.minecraft.world.level.block.state.properties.BlockStateProperties.MOISTURE, 7));
                    }
                }

                // Boosted growth in flourishing/sacred land
                if (level.getRandom().nextFloat() < 0.5f) {
                    event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.GROW);
                }
            }
        }

        // --- Three Sisters Companion Planting Synergy Scan ---
        boolean hasStalk = false; // Sister 1: Sweetgrass / Corn / Wheat
        boolean hasFixer = false; // Sister 2: Soybean / Nitrogen Fixer
        boolean hasCover = false; // Sister 3: Beetroot / Carrot / Pumpkin / Melon

        int radius = 3;
        int stressedNeighbors = 0;
        int healthyNeighbors = 0;
        int sameCropNeighbors = 0;

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos neighborCrop = cropPos.offset(x, 0, z);
                BlockState neighborState = level.getBlockState(neighborCrop);
                Block nBlock = neighborState.getBlock();

                if (nBlock instanceof CropBlock || nBlock instanceof net.minecraft.world.level.block.StemBlock) {
                    if (nBlock == event.getState().getBlock()) {
                        if (x != 0 || z != 0)
                            sameCropNeighbors++;
                    }

                    if (isNitrogenDepleter(nBlock)) {
                        hasStalk = true;
                    }
                    if (isNitrogenFixer(nBlock)) {
                        hasFixer = true;
                    }
                    if (nBlock == Blocks.BEETROOTS || nBlock == Blocks.CARROTS
                            || nBlock == Blocks.PUMPKIN_STEM || nBlock == Blocks.MELON_STEM
                            || nBlock == Blocks.ATTACHED_PUMPKIN_STEM || nBlock == Blocks.ATTACHED_MELON_STEM) {
                        hasCover = true;
                    }

                    if (x != 0 || z != 0) {
                        BlockPos neighborSoil = neighborCrop.below();
                        net.minecraft.world.level.chunk.LevelChunk neighborChunk = level.getChunkAt(neighborSoil);
                        ModSoilRotationAttachment neighborAttachment = neighborChunk
                                .getData(ModDataAttachments.SOIL_ROTATION.get());
                        if (neighborAttachment != null) {
                            ModSoilRotationAttachment.BlockSoilData nData = neighborAttachment
                                    .getBlockData(neighborSoil);
                            if (nData != null) {
                                if (nData.getVitality() > 80f)
                                    healthyNeighbors++;
                                else if (nData.getVitality() < 20f)
                                    stressedNeighbors++;
                            }
                        }
                    }
                }
            }
        }

        // Apply Three Sisters Synergy if all 3 are present within 3 blocks
        if (hasStalk && hasFixer && hasCover) {
            if (data.getVitality() < 100f) {
                data.setVitality(Math.min(100f, data.getVitality() + 2f)); // Regenerates vitality naturally!
                soilAttachment.setBlockData(soilPos, data);
                soilChunk.markUnsaved();
            }
            if (harmony != null) {
                harmony.threeSistersActive = true;
                harmony.recordEvent("threeSisters", level.getGameTime(), false, 24000);
                chunk.markUnsaved();
            }
            event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.GROW);
            return;
        }

        // If rotated → boost growth & award +1 Vitality when reaching full maturity
        if (data.isRotated()
                && event.getResult() != net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW) {
            if (event.getState().getBlock() instanceof CropBlock crop) {
                if (crop.getAge(event.getState()) + 1 >= crop.getMaxAge()) {
                    if (data.getVitality() < 100f) {
                        data.setVitality(Math.min(100f, data.getVitality() + 1f));
                        soilAttachment.setBlockData(soilPos, data);
                        soilChunk.markUnsaved();
                    }
                }
            }
            event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.GROW);
        }

        boolean lastOfItsKind = sameCropNeighbors == 0;
        if (lastOfItsKind) {
            stressedNeighbors += 2; // Isolation stress
        }

        // Chunk harmony also contributes to stress/health
        if (harmony != null) {
            if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DEAD
                    || harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DISTURBED) {
                stressedNeighbors++;
            } else if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.SACRED
                    || harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.FLOURISHING) {
                healthyNeighbors++;
            }
        }

        // Evaluate Network Effects
        if (stressedNeighbors > healthyNeighbors + 1) {
            if (level.getRandom().nextFloat() < 0.1f * (stressedNeighbors - healthyNeighbors)) {
                level.setBlockAndUpdate(cropPos, Blocks.DEAD_BUSH.defaultBlockState());
                event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW);
                return;
            } else if (level.getRandom().nextFloat() < 0.6f) {
                event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW);
                return;
            }
        } else if (healthyNeighbors > stressedNeighbors) {
            if (level.getRandom().nextFloat() < 0.2f * (healthyNeighbors - stressedNeighbors)) {
                event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.GROW);
                return;
            }
        }

        // Base Vitality growth impact
        if (data.getVitality() > 80f
                && event.getResult() != net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW) {
            if (level.getRandom().nextFloat() < 0.3f) {
                event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.GROW);
            }
        } else if (data.getVitality() < 20f) {
            if (level.getRandom().nextFloat() < 0.5f) {
                event.setResult(net.neoforged.neoforge.event.level.block.CropGrowEvent.Pre.Result.DO_NOT_GROW);
            }
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (player == null)
            return;

        Level level = (Level) event.getLevel();
        if (level.isClientSide())
            return;

        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pos);
        net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                .getData(ModDataAttachments.CHUNK_HARMONY.get());

        if (harmony == null)
            return;

        // Habitat Destruction
        if (state.is(Blocks.BEE_NEST) || state.is(Blocks.TURTLE_EGG)) {
            harmony.recordEvent("habitatDestroyed", level.getGameTime(), true, 24000);
            chunk.markUnsaved();
        }

        // Reforested Cancellation
        if (state.is(BlockTags.LOGS)) {
            BlockPos toRemove = null;
            for (BlockPos planted : harmony.plantedTreePositions) {
                if (planted.getX() == pos.getX() && planted.getZ() == pos.getZ()) {
                    if (pos.getY() >= planted.getY() && pos.getY() <= planted.getY() + 5) {
                        toRemove = planted;
                        break;
                    }
                }
            }
            if (toRemove != null) {
                harmony.plantedTreePositions.remove(toRemove);
                harmony.cancelEvent("reforested");
                chunk.markUnsaved();
            }
        }

        // Crop Harvest & Immature Destruction Handling
        if (state.getBlock() instanceof CropBlock crop) {
            BlockPos soilPos = pos.below();
            net.minecraft.world.level.chunk.LevelChunk soilChunk = level.getChunkAt(soilPos);
            ModSoilRotationAttachment soilAttachment = soilChunk.getData(ModDataAttachments.SOIL_ROTATION.get());
            ModSoilRotationAttachment.BlockSoilData soilData = soilAttachment != null ? soilAttachment.getBlockData(soilPos) : null;

            if (crop.isMaxAge(state)) {
                // Mature Harvest: record completed crop type
                if (soilData != null) {
                    soilData.setLastCropType(BuiltInRegistries.BLOCK.getKey(crop).toString());
                    soilAttachment.setBlockData(soilPos, soilData);
                    soilChunk.markUnsaved();
                }

                // Check if broken with heavy tools (axe, hoe, shovel, pickaxe, sword) vs gentle harvest
                ItemStack mainHand = player.getMainHandItem();
                boolean usedTool = mainHand.is(net.minecraft.tags.ItemTags.AXES)
                        || mainHand.is(net.minecraft.tags.ItemTags.HOES)
                        || mainHand.is(net.minecraft.tags.ItemTags.PICKAXES)
                        || mainHand.is(net.minecraft.tags.ItemTags.SHOVELS)
                        || mainHand.is(net.minecraft.tags.ItemTags.SWORDS);

                if (usedTool) {
                    if (soilData != null) {
                        soilData.setVitality(soilData.getVitality() - 1.0f); // Uprooting penalty
                        soilAttachment.setBlockData(soilPos, soilData);
                        soilChunk.markUnsaved();
                    }
                    harmony.recordEvent("soilDisturbed", level.getGameTime(), true, 24000);
                    chunk.markUnsaved();
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eUprooted with tools: Roots were torn from the earth (-1.0 Vitality). Gentle hand-harvesting preserves the root crown."));
                }

                boolean hasPermission = PermissionTracker.hasPermission(player, pos, level.getGameTime());
                if (hasPermission) {
                    harmony.recordEvent("honorableHarvest", level.getGameTime(), false, 24000);
                    Block.popResource(level, pos, new net.minecraft.world.item.ItemStack(crop.asItem()));
                    if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
                                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.2, 0.2, 0.2, 0.01);
                    }
                }
                if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.SACRED) {
                    if (level.getRandom().nextFloat() < 0.25f) {
                        Block.popResource(level, pos, new net.minecraft.world.item.ItemStack(crop.asItem()));
                    }
                }
            } else {
                // Immature Crop Uprooted: Soil Disturbed (-0.5 Vitality penalty)
                if (soilData != null) {
                    soilData.setVitality(soilData.getVitality() - 0.5f);
                    soilAttachment.setBlockData(soilPos, soilData);
                    soilChunk.markUnsaved();
                }
                harmony.recordEvent("soilDisturbed", level.getGameTime(), true, 24000);
                chunk.markUnsaved();
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou uprooted an immature plant. The soil was disturbed (-0.5 Vitality)."));
            }
        }
    }

    @SubscribeEvent
    public static void onTreeGrow(BlockGrowFeatureEvent event) {
        Level level = (Level) event.getLevel();
        BlockPos pos = event.getPos();
        net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pos);
        net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                .getData(ModDataAttachments.CHUNK_HARMONY.get());

        if (harmony != null) {
            // Checked for logging
        }
    }

    @SubscribeEvent
    public static void onItemEntityTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity itemEntity))
            return;
        if (itemEntity.level().isClientSide())
            return;
        if (!itemEntity.onGround())
            return;

        // Wait until it has settled for a bit (e.g., 60 ticks = 3 seconds)
        if (itemEntity.getAge() % 60 != 0 || itemEntity.getAge() < 60)
            return;

        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty())
            return;

        boolean isCrop = stack.is(net.minecraft.tags.ItemTags.VILLAGER_PLANTABLE_SEEDS)
                || stack.is(net.minecraft.tags.ItemTags.FLOWERS) || stack.is(net.minecraft.tags.ItemTags.LEAVES)
                || stack.is(net.minecraft.tags.ItemTags.SAPLINGS);
        if (stack.getItem() instanceof net.minecraft.world.item.BlockItem bi
                && bi.getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
            isCrop = true;
        }
        if (stack.getItem() == net.criticalstrategy.natureswaymod.item.ModItems.BRAIDED_SWEETGRASS.get()
                || stack.getItem() == net.criticalstrategy.natureswaymod.item.ModItems.SWEETGRASS.get()) {
            isCrop = true;
        }

        if (!isCrop)
            return;

        BlockPos pos = itemEntity.blockPosition().below();
        Level level = itemEntity.level();
        BlockState state = level.getBlockState(pos);

        if (state.is(net.minecraft.world.level.block.Blocks.DIRT)
                || state.is(net.minecraft.world.level.block.Blocks.FARMLAND)
                || state.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
            net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkAt(pos);
            ModSoilRotationAttachment soil = chunk.getData(ModDataAttachments.SOIL_ROTATION.get());
            if (soil != null) {
                ModSoilRotationAttachment.BlockSoilData data = soil.getBlockData(pos);
                if (data == null) {
                    float initialVitality = 50f; // Default resting
                    net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                            .getData(ModDataAttachments.CHUNK_HARMONY.get());
                    if (harmony != null) {
                        initialVitality = switch (harmony.currentState) {
                            case SACRED -> 100f;
                            case FLOURISHING -> 80f;
                            case RESTING -> 50f;
                            case DISTURBED -> 30f;
                            case DEAD -> 10f;
                        };
                        harmony.recordEvent("soilDisturbed", level.getGameTime(), true, 24000);
                        chunk.markUnsaved();
                    }
                    data = new ModSoilRotationAttachment.BlockSoilData(true, "", initialVitality, "", 0);
                }

                String offeringName = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

                // Diminishing returns calculation
                float baseGain = stack.getItem() == net.criticalstrategy.natureswaymod.item.ModItems.BRAIDED_SWEETGRASS
                        .get() ? 40f : 20f;
                if (offeringName.equals(data.getLastOffering())) {
                    data.setOfferingCount(data.getOfferingCount() + 1);
                } else {
                    data.setLastOffering(offeringName);
                    data.setOfferingCount(1);
                }

                // Penalty for spamming the same offering
                float multiplier = Math.max(0f, 1f - (data.getOfferingCount() * 0.25f)); // 1.0, 0.75, 0.5, 0.25, 0.0
                float actualGain = baseGain * multiplier;

                if (actualGain > 0f) {
                    if (data.getVitality() < 100f) {
                        data.setVitality(Math.min(100f, data.getVitality() + actualGain));
                    }
                    soil.setBlockData(pos, data);
                    chunk.markUnsaved();

                    // Cleansing/Soothing the Mycorrhizal Network
                    net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment harmony = chunk
                            .getData(ModDataAttachments.CHUNK_HARMONY.get());
                    if (harmony != null) {
                        harmony.recordEvent("giftOffered", level.getGameTime(), false, 24000);
                        harmony.recordReciprocity(level.getGameTime());
                        if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DEAD
                                || harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DISTURBED) {
                            harmony.progress += 0.2f; // Active restoration
                            if (harmony.progress >= 1.0f) {
                                harmony.progress = 0f;
                                if (harmony.currentState == net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DEAD) {
                                    harmony.currentState = net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.DISTURBED;
                                } else {
                                    harmony.currentState = net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment.State.RESTING;
                                }
                            }
                        }
                    }

                    // Consume 1 item
                    stack.shrink(1);
                    if (stack.isEmpty()) {
                        itemEntity.discard();
                    } else {
                        itemEntity.setItem(stack);
                    }

                    // Particles & Sound for Mycorrhizal Network consumption
                    if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.COMPOSTER,
                                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 15, 0.3, 0.3, 0.3, 0.0);
                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING,
                                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 20, 0.4, 0.4, 0.4, 0.1);
                        serverLevel.playSound(null, pos, net.minecraft.sounds.SoundEvents.COMPOSTER_READY,
                                net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        if (CropHarvestTracker.isEligibleCrop(state)) {
            if (!event.getEntity().getMainHandItem().isEmpty()) {
                return;
            }
            if (!level.isClientSide()) {
                CropHarvestTracker.registerInteraction(event.getEntity(), pos, level.getGameTime());
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        net.minecraft.world.entity.player.Player player = event.getEntity();
        Level level = player.level();
        if (level.isClientSide())
            return; // Server only!

        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel
                && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            // Update crop pinch harvest tracker on every server tick
            CropHarvestTracker.updatePlayerHarvest(serverPlayer, serverLevel);

            if (level.getGameTime() % 10 != 0)
                return;

            // Update gaze permission tracker
            PermissionTracker.updatePlayerGaze(player, serverLevel);

            net.minecraft.world.level.ChunkPos playerChunk = player.chunkPosition();

            // Check if player is holding Mycorrhizal Lens
            boolean holdingLens = player.getMainHandItem()
                    .getItem() == net.criticalstrategy.natureswaymod.item.ModItems.MYCORRHIZAL_LENS.get() ||
                    player.getOffhandItem().getItem() == net.criticalstrategy.natureswaymod.item.ModItems.MYCORRHIZAL_LENS
                            .get();

            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (serverLevel.hasChunk(playerChunk.x() + x, playerChunk.z() + z)) {
                        net.minecraft.world.level.chunk.LevelChunk chunk = serverLevel.getChunk(playerChunk.x() + x,
                                playerChunk.z() + z);
                        ModSoilRotationAttachment soil = chunk.getData(ModDataAttachments.SOIL_ROTATION.get());
                        if (soil != null) {
                            for (java.util.Map.Entry<BlockPos, ModSoilRotationAttachment.BlockSoilData> entry : soil
                                    .getAllBlockData().entrySet()) {
                                BlockPos pos = entry.getKey();
                                if (pos.distSqr(player.blockPosition()) < 1024) {
                                    float vitality = entry.getValue().getVitality();

                                    // Ambient particles
                                    if (!holdingLens) {
                                        if (vitality > 80f && serverLevel.getRandom().nextFloat() < 0.2f) {
                                            serverLevel.sendParticles(serverPlayer,
                                                    net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, false,
                                                    false, pos.getX() + serverLevel.getRandom().nextFloat(),
                                                    pos.getY() + 1.1, pos.getZ() + serverLevel.getRandom().nextFloat(),
                                                    1, 0, 0, 0, 0);
                                        } else if (vitality < 20f && serverLevel.getRandom().nextFloat() < 0.3f) {
                                            serverLevel.sendParticles(serverPlayer,
                                                    net.minecraft.core.particles.ParticleTypes.ASH, false, false,
                                                    pos.getX() + serverLevel.getRandom().nextFloat(), pos.getY() + 1.1,
                                                    pos.getZ() + serverLevel.getRandom().nextFloat(), 0, 0, 0.05, 0,
                                                    1.0);
                                        }
                                    } else {
                                        // Active Lens Visualization
                                        if (serverLevel.getRandom().nextFloat() < 0.8f) { // High particle rate when
                                                                                          // holding Lens
                                            net.minecraft.core.particles.SimpleParticleType pt = vitality > 80f
                                                    ? net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER
                                                    : (vitality < 20f ? net.minecraft.core.particles.ParticleTypes.SMOKE
                                                            : net.minecraft.core.particles.ParticleTypes.ENCHANT);
                                            serverLevel.sendParticles(serverPlayer, pt, false, false, pos.getX() + 0.5,
                                                    pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0, 0.1, 0, 1.0);

                                            // Draw flow connections to neighbors
                                            if (serverLevel.getBlockState(pos.above())
                                                    .getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
                                                for (BlockPos offset : new BlockPos[] { pos.north(), pos.south(),
                                                        pos.east(), pos.west() }) {
                                                    if (serverLevel.getBlockState(offset.above())
                                                            .getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
                                                        // Spawn moving particle towards neighbor
                                                        double dx = (offset.getX() - pos.getX()) * 0.1;
                                                        double dz = (offset.getZ() - pos.getZ()) * 0.1;
                                                        serverLevel.sendParticles(serverPlayer,
                                                                net.minecraft.core.particles.ParticleTypes.END_ROD,
                                                                false, false, pos.getX() + 0.5, pos.getY() + 1.2,
                                                                pos.getZ() + 0.5, 0, dx, 0, dz, 1.0);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}