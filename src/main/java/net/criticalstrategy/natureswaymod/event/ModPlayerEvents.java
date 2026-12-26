package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.List;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModPlayerEvents {

    public static final TagKey<EntityType<?>> HOSTILE_CUSTOM = TagKey.create(
            Registries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath("natureswaymod", "hostile_custom")    );

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();

        // Ensure we are on the server side
        if (player.level().isClientSide()) return;

        // Get the chunk the player is currently in
        LevelChunk chunk = player.level().getChunkAt(player.blockPosition());

        // Get the Harmony attachment for the chunk
        ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

        if (harmony == null) {
            player.sendSystemMessage(
                    net.minecraft.network.chat.Component.literal("This land has no harmony data yet.")
            );
            return;
        }

        // Send the current chunk state to the player
        player.sendSystemMessage(
                net.minecraft.network.chat.Component.literal(
                        "The land around you is: " + harmony.currentState.name().toLowerCase()
                )
        );
    }

    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 40 != 0) return;

        LevelChunk chunk = player.level().getChunkAt(player.blockPosition());
        ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
        if (harmony == null) return;

        // Subtle ambient atmospheric feedback instead of artificial RPG status buffs
        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            if (harmony.currentState == ModHarmonyAttachment.State.SACRED) {
                if (serverLevel.getRandom().nextFloat() < 0.3f) {
                    serverLevel.sendParticles(serverPlayer, net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, false, false,
                            player.getX() + (serverLevel.getRandom().nextFloat() - 0.5) * 2,
                            player.getY() + 0.5 + serverLevel.getRandom().nextFloat(),
                            player.getZ() + (serverLevel.getRandom().nextFloat() - 0.5) * 2,
                            1, 0, 0, 0, 0);
                }
            } else if (harmony.currentState == ModHarmonyAttachment.State.DEAD) {
                if (serverLevel.getRandom().nextFloat() < 0.4f) {
                    serverLevel.sendParticles(serverPlayer, net.minecraft.core.particles.ParticleTypes.ASH, false, false,
                            player.getX() + (serverLevel.getRandom().nextFloat() - 0.5) * 2,
                            player.getY() + 0.5 + serverLevel.getRandom().nextFloat(),
                            player.getZ() + (serverLevel.getRandom().nextFloat() - 0.5) * 2,
                            2, 0, -0.02, 0, 0.05);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (player == null || event.getLevel().isClientSide()) return;

        LevelChunk chunk = player.level().getChunkAt(event.getPos());
        ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
        if (harmony == null) return;

        net.minecraft.world.item.ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.isEmpty() && mainHand.isDamageableItem()) {
            if (harmony.currentState == ModHarmonyAttachment.State.SACRED) {
                // Sacred chunk: 15% durability preservation (heal back 1 durability if damaged)
                if (player.getRandom().nextFloat() < 0.15f) {
                    if (mainHand.getDamageValue() > 0) {
                        mainHand.setDamageValue(mainHand.getDamageValue() - 1);
                    }
                    if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                        serverLevel.sendParticles(serverPlayer, net.minecraft.core.particles.ParticleTypes.GLOW, false, false,
                                player.getX(), player.getY() + 1.0, player.getZ(), 3, 0.2, 0.2, 0.2, 0.05);
                    }
                }
            } else if (harmony.currentState == ModHarmonyAttachment.State.DEAD) {
                // Dead chunk: accelerated tool wear (25% chance of extra durability loss)
                if (player.getRandom().nextFloat() < 0.25f) {
                    mainHand.setDamageValue(mainHand.getDamageValue() + 1);
                    if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                        serverLevel.sendParticles(serverPlayer, net.minecraft.core.particles.ParticleTypes.SMOKE, false, false,
                                player.getX(), player.getY() + 1.0, player.getZ(), 2, 0.1, 0.1, 0.1, 0.02);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {

        // Only care if killer is a player
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        LivingEntity victim = event.getEntity();
        Level level = player.level();

        if (level.isClientSide()) return;

        // Identify the chunk where the death occurred
        LevelChunk chunk = level.getChunkAt(victim.blockPosition());
        ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
        if (harmony == null) return;

        // ----- HOSTILE KILL -----
        if (victim instanceof net.minecraft.world.entity.monster.Monster) {

            // Record a normal hostile kill (neutral / mildly positive)
            harmony.recordEvent("enemyKilled", level.getGameTime(), false, 24000);
            chunk.markUnsaved();
            return;
        }

        // ----- OVERKILL (last nearby of its kind) -----
        if (isFarmAnimal(victim)) {
            boolean lastNearby = isLastNearbyOfSameType(victim, level, 32);

            if (lastNearby) {
                // Record excessive killing
                harmony.recordEvent("overkilled", level.getGameTime(), true, 24000);
                chunk.markUnsaved();
            }
        }
    }

    private static boolean isFarmAnimal(LivingEntity entity) {
        return entity.getType() == EntityType.COW
                || entity.getType() == EntityType.SHEEP
                || entity.getType() == EntityType.PIG
                || entity.getType() == EntityType.CHICKEN
                || entity.getType() == EntityType.BEE;
    }

    private static boolean isLastNearbyOfSameType(LivingEntity victim, Level level, double radius) {
        List<LivingEntity> nearby = level.getEntitiesOfClass(
                LivingEntity.class,
                victim.getBoundingBox().inflate(radius),
                e -> e.getType() == victim.getType() && e != victim
        );

        return nearby.isEmpty();
    }

    private static boolean isCropBlock(BlockState state) {
        Block block = state.getBlock();
        return block instanceof net.minecraft.world.level.block.CropBlock;
    }

    @SubscribeEvent
    public static void onEntityTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.LivingEntity entity)) return;
        if (entity.level().isClientSide() || entity.tickCount % 20 != 0) return;

        if (entity instanceof net.minecraft.world.entity.animal.Animal animal) {
            LevelChunk chunk = animal.level().getChunkAt(animal.blockPosition());
            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony == null) return;

            if (animal.isBaby()) {
                if (harmony.currentState == ModHarmonyAttachment.State.FLOURISHING || harmony.currentState == ModHarmonyAttachment.State.SACRED) {
                    int currentAge = animal.getAge();
                    if (currentAge < 0) {
                        int boost = harmony.currentState == ModHarmonyAttachment.State.SACRED ? 10 : 4;
                        animal.setAge(Math.min(0, currentAge + boost));
                    }
                }
            } else {
                // Passive Mob Generosity: Mature animals in sacred/flourishing land share gifts
                if (harmony.currentState == ModHarmonyAttachment.State.SACRED || harmony.currentState == ModHarmonyAttachment.State.FLOURISHING) {
                    float giftChance = harmony.currentState == ModHarmonyAttachment.State.SACRED ? 0.02f : 0.008f;
                    if (animal.level().getRandom().nextFloat() < giftChance) {
                        net.minecraft.world.item.ItemStack gift = getAnimalGift(animal);
                        if (!gift.isEmpty() && animal.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                            net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(
                                    serverLevel, animal.getX(), animal.getY() + 0.5, animal.getZ(), gift
                            );
                            item.setDefaultPickUpDelay();
                            serverLevel.addFreshEntity(item);
                            serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                                    animal.getX(), animal.getY() + 0.8, animal.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
                            harmony.recordEvent("faunaCared", serverLevel.getGameTime(), false, 24000);
                            chunk.markUnsaved();
                        }
                    }
                }
            }
        }
    }

    private static net.minecraft.world.item.ItemStack getAnimalGift(net.minecraft.world.entity.animal.Animal animal) {
        EntityType<?> type = animal.getType();
        if (type == EntityType.COW) {
            return new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE_MEAL);
        } else if (type == EntityType.SHEEP) {
            return new net.minecraft.world.item.ItemStack(net.criticalstrategy.natureswaymod.item.ModItems.SWEETGRASS_SEEDS.get());
        } else if (type == EntityType.CHICKEN) {
            return new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FEATHER);
        } else if (type == EntityType.PIG) {
            return new net.minecraft.world.item.ItemStack(net.criticalstrategy.natureswaymod.item.ModItems.SOYBEAN.get());
        } else if (type == EntityType.BEE) {
            return new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.HONEYCOMB);
        }
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;
        
        BlockState state = level.getBlockState(event.getPos());
        if (state.is(net.minecraft.world.level.block.Blocks.COMPOSTER)) {
            net.minecraft.world.item.ItemStack stack = event.getItemStack();
            if (!stack.isEmpty() && net.minecraft.world.level.block.ComposterBlock.getValue(stack) > 0.0F) {
                int levelValue = state.getValue(net.minecraft.world.level.block.ComposterBlock.LEVEL);
                if (levelValue < 7) {
                    LevelChunk chunk = level.getChunkAt(event.getPos());
                    ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                    if (harmony != null) {
                        harmony.recordEvent("compostAdded", level.getGameTime(), false, 24000);
                        chunk.markUnsaved();
                    }
                }
            }
        }
    }
    @SubscribeEvent
    public static void onBonemeal(net.neoforged.neoforge.event.entity.player.BonemealEvent event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;
        
        BlockState state = level.getBlockState(event.getPos());
        if (state.is(net.minecraft.tags.BlockTags.FLOWERS) || state.is(net.minecraft.tags.BlockTags.DIRT)) {
            LevelChunk chunk = level.getChunkAt(event.getPos());
            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null) {
                harmony.recordEvent("cultivated", level.getGameTime(), false, 24000);
                chunk.markUnsaved();
            }
        }
    }

    @SubscribeEvent
    public static void onBabySpawn(net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent event) {
        Player player = event.getCausedByPlayer();
        if (player == null) return;
        
        Level level = player.level();
        if (level.isClientSide()) return;
        
        LevelChunk chunk = level.getChunkAt(player.blockPosition());
        ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
        if (harmony != null) {
            harmony.recordEvent("faunaCared", level.getGameTime(), false, 24000);
            chunk.markUnsaved();
        }
    }

}
