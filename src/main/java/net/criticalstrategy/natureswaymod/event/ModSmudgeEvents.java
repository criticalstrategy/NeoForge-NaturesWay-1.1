package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModSmudgeEvents {

    public static final int SMUDGE_DURATION = 1200; // 60 seconds (1200 ticks)
    public static final double RADIUS = 16.0;
    public static final double RADIUS_SQR = RADIUS * RADIUS;

    public static class ActiveSmudge {
        public final BlockPos pos;
        public final int totalDuration;
        public int ticksRemaining;

        public ActiveSmudge(BlockPos pos, int duration) {
            this.pos = pos;
            this.totalDuration = duration;
            this.ticksRemaining = duration;
        }
    }

    private static final Map<ResourceKey<Level>, Map<BlockPos, ActiveSmudge>> ACTIVE_SMUDGES = new ConcurrentHashMap<>();

    public static void registerSmudge(ResourceKey<Level> dim, BlockPos pos, int duration) {
        ACTIVE_SMUDGES.computeIfAbsent(dim, k -> new ConcurrentHashMap<>()).put(pos, new ActiveSmudge(pos, duration));
    }

    public static boolean isSmudging(ResourceKey<Level> dim, BlockPos pos) {
        Map<BlockPos, ActiveSmudge> map = ACTIVE_SMUDGES.get(dim);
        return map != null && map.containsKey(pos);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        ItemStack heldItem = event.getItemStack();

        if (heldItem.getItem() != ModItems.BRAIDED_SWEETGRASS.get()) {
            return;
        }

        BlockState state = level.getBlockState(pos);
        boolean isCampfire = state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE);
        boolean isSmoker = state.is(Blocks.SMOKER);

        if (!isCampfire && !isSmoker) {
            return;
        }

        Player player = event.getEntity();

        if (isCampfire) {
            boolean isLit = state.hasProperty(CampfireBlock.LIT) && state.getValue(CampfireBlock.LIT);
            if (!isLit) {
                if (!level.isClientSide()) {
                    player.sendSystemMessage(Component.literal("§7The campfire must be lit to burn sweetgrass."));
                }
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
                return;
            }
        }

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            if (isSmoker && state.hasProperty(SmokerBlock.LIT) && !state.getValue(SmokerBlock.LIT)) {
                serverLevel.setBlockAndUpdate(pos, state.setValue(SmokerBlock.LIT, true));
            }

            if (!player.isCreative()) {
                heldItem.shrink(1);
            }

            registerSmudge(level.dimension(), pos, SMUDGE_DURATION);

            // Initial audio & celebratory burst
            serverLevel.playSound(null, pos, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 1.0f, 1.0f);
            serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2f, 1.1f);
            serverLevel.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.8f, 1.2f);

            serverLevel.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 20, 0.2, 0.5, 0.2, 0.05);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
            serverLevel.sendParticles(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.01);

            player.sendSystemMessage(Component.literal("§aThe fragrant smoke of braided sweetgrass rises, blessing the land and soothing all living things."));

            // Immediate initial harmony cleansing on surrounding chunks
            applyHarmonyCleansing(serverLevel, pos);
        }

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (level.isClientSide() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Map<BlockPos, ActiveSmudge> smudges = ACTIVE_SMUDGES.get(serverLevel.dimension());
        if (smudges == null || smudges.isEmpty()) {
            return;
        }

        Iterator<Map.Entry<BlockPos, ActiveSmudge>> iterator = smudges.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<BlockPos, ActiveSmudge> entry = iterator.next();
            BlockPos pos = entry.getKey();
            ActiveSmudge smudge = entry.getValue();

            if (!serverLevel.isLoaded(pos)) {
                continue;
            }

            BlockState state = serverLevel.getBlockState(pos);
            boolean isCampfire = state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE);
            boolean isSmoker = state.is(Blocks.SMOKER);

            if (!isCampfire && !isSmoker) {
                iterator.remove();
                continue;
            }

            if (isCampfire && state.hasProperty(CampfireBlock.LIT) && !state.getValue(CampfireBlock.LIT)) {
                iterator.remove();
                continue;
            }

            tickSmudge(serverLevel, pos, smudge);

            smudge.ticksRemaining--;
            if (smudge.ticksRemaining <= 0) {
                serverLevel.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 0.9f);
                iterator.remove();
            }
        }
    }

    private static void tickSmudge(ServerLevel level, BlockPos center, ActiveSmudge smudge) {
        long gameTime = level.getGameTime();

        // 1. Fragrant white smoke particles
        // Dense rising smoke column at center every 2 ticks
        if (gameTime % 2 == 0) {
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    center.getX() + 0.5, center.getY() + 0.7, center.getZ() + 0.5,
                    2, 0.15, 0.2, 0.15, 0.03);
            if (gameTime % 4 == 0) {
                level.sendParticles(ParticleTypes.GLOW,
                        center.getX() + 0.5, center.getY() + 0.9, center.getZ() + 0.5,
                        1, 0.2, 0.2, 0.2, 0.01);
            }
        }

        // Ambient fragrant white smoke particles dispersed across the 16-block radius every 3 ticks
        if (gameTime % 3 == 0) {
            for (int i = 0; i < 4; i++) {
                double offsetX = (level.getRandom().nextDouble() * 2 - 1) * RADIUS;
                double offsetY = (level.getRandom().nextDouble() * 2 - 1) * (RADIUS * 0.6);
                double offsetZ = (level.getRandom().nextDouble() * 2 - 1) * RADIUS;

                if (offsetX * offsetX + offsetY * offsetY + offsetZ * offsetZ <= RADIUS_SQR) {
                    double px = center.getX() + 0.5 + offsetX;
                    double py = center.getY() + 0.5 + offsetY;
                    double pz = center.getZ() + 0.5 + offsetZ;

                    level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, py, pz, 1, 0.1, 0.1, 0.1, 0.005);
                    if (level.getRandom().nextFloat() < 0.25f) {
                        level.sendParticles(ParticleTypes.WAX_OFF, px, py, pz, 1, 0.1, 0.1, 0.1, 0.01);
                    }
                }
            }
        }

        // Subtle ambient smoldering chime
        if (gameTime % 80 == 0) {
            level.playSound(null, center, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5f, 1.1f);
        }

        // 2. Pacify hostile mobs in the 16-block radius every 5 ticks
        if (gameTime % 5 == 0) {
            AABB radiusBox = new AABB(center).inflate(RADIUS);
            var mobs = level.getEntitiesOfClass(Monster.class, radiusBox, m -> m.distanceToSqr(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5) <= RADIUS_SQR);

            for (Monster monster : mobs) {
                if (monster.getTarget() != null) {
                    monster.setTarget(null);
                }
                if (monster.getLastHurtByMob() != null) {
                    monster.setLastHurtByMob(null);
                }
                monster.getNavigation().stop();

                if (gameTime % 20 == 0) {
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            monster.getX(), monster.getY() + monster.getEyeHeight() + 0.3, monster.getZ(),
                            2, 0.2, 0.2, 0.2, 0.01);
                }
            }
        }

        // 3. Increase soil vitality in the 16-block area every 40 ticks (2 seconds)
        if (gameTime % 40 == 0) {
            increaseSoilVitalityInArea(level, center);
        }

        // 4. Record "cleansed" harmony memory and reciprocity every 200 ticks (10 seconds)
        if (gameTime % 200 == 0) {
            applyHarmonyCleansing(level, center);
        }
    }

    private static void increaseSoilVitalityInArea(ServerLevel level, BlockPos center) {
        int minChunkX = (center.getX() - (int) RADIUS) >> 4;
        int maxChunkX = (center.getX() + (int) RADIUS) >> 4;
        int minChunkZ = (center.getZ() - (int) RADIUS) >> 4;
        int maxChunkZ = (center.getZ() + (int) RADIUS) >> 4;

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;

                LevelChunk chunk = level.getChunk(cx, cz);
                ModSoilRotationAttachment soil = chunk.getData(ModDataAttachments.SOIL_ROTATION.get());
                if (soil == null) continue;

                boolean changed = false;

                // 1. Boost all existing tracked soil blocks within radius
                for (Map.Entry<BlockPos, ModSoilRotationAttachment.BlockSoilData> entry : soil.getAllBlockData().entrySet()) {
                    BlockPos soilPos = entry.getKey();
                    if (soilPos.distSqr(center) <= RADIUS_SQR) {
                        ModSoilRotationAttachment.BlockSoilData data = entry.getValue();
                        if (data.getVitality() < 100.0f) {
                            data.setVitality(Math.min(100.0f, data.getVitality() + 1.0f));
                            changed = true;

                            if (level.getRandom().nextFloat() < 0.2f) {
                                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                        soilPos.getX() + 0.5, soilPos.getY() + 1.1, soilPos.getZ() + 0.5,
                                        1, 0.2, 0.1, 0.2, 0.01);
                            }
                        }
                    }
                }

                // 2. Discover untracked farmland / dirt blocks within radius
                int minX = Math.max(cx << 4, center.getX() - (int) RADIUS);
                int maxX = Math.min((cx << 4) + 15, center.getX() + (int) RADIUS);
                int minZ = Math.max(cz << 4, center.getZ() - (int) RADIUS);
                int maxZ = Math.min((cz << 4) + 15, center.getZ() + (int) RADIUS);
                int minY = Math.max(level.getMinY(), center.getY() - (int) RADIUS);
                int maxY = Math.min(level.getMaxY(), center.getY() + (int) RADIUS);

                // Sample random blocks per chunk to discover farmland
                for (int s = 0; s < 12; s++) {
                    int rx = minX + level.getRandom().nextInt(maxX - minX + 1);
                    int rz = minZ + level.getRandom().nextInt(maxZ - minZ + 1);
                    int ry = minY + level.getRandom().nextInt(maxY - minY + 1);
                    BlockPos scanPos = new BlockPos(rx, ry, rz);

                    if (scanPos.distSqr(center) <= RADIUS_SQR) {
                        BlockState bState = level.getBlockState(scanPos);
                        if (bState.is(Blocks.FARMLAND)) {
                            if (soil.getBlockData(scanPos) == null) {
                                ModSoilRotationAttachment.BlockSoilData newData =
                                        new ModSoilRotationAttachment.BlockSoilData(true, "", 55.0f, "", 0);
                                soil.setBlockData(scanPos, newData);
                                changed = true;
                                level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                        scanPos.getX() + 0.5, scanPos.getY() + 1.1, scanPos.getZ() + 0.5,
                                        2, 0.2, 0.1, 0.2, 0.01);
                            }
                        }
                    }
                }

                if (changed) {
                    chunk.markUnsaved();
                }
            }
        }
    }

    private static void applyHarmonyCleansing(ServerLevel level, BlockPos center) {
        int minChunkX = (center.getX() - (int) RADIUS) >> 4;
        int maxChunkX = (center.getX() + (int) RADIUS) >> 4;
        int minChunkZ = (center.getZ() - (int) RADIUS) >> 4;
        int maxChunkZ = (center.getZ() + (int) RADIUS) >> 4;

        long gameTime = level.getGameTime();

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;

                LevelChunk chunk = level.getChunk(cx, cz);
                ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                if (harmony != null) {
                    harmony.recordEvent("cleansed", gameTime, false, 24000);
                    harmony.recordReciprocity(gameTime);
                    chunk.markUnsaved();
                }
            }
        }
    }
}
