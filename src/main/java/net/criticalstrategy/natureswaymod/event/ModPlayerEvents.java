package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.harmony.HarmonyManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.List;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class PlayerEvents {

    public static final TagKey<EntityType<?>> HOSTILE_CUSTOM = TagKey.create(
            Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("natureswaymod", "hostile_custom")    );

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        HarmonyManager harmony = player.getData(ModDataAttachments.PLAYER_HARMONY.get());

        player.sendSystemMessage(
                net.minecraft.network.chat.Component.literal(
                        "Welcome back! Your harmony is: " + harmony.getHarmony()
                )
        );
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {

        // Only care if killer is a player
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }

        LivingEntity victim = event.getEntity();
        HarmonyManager harmony = player.getData(ModDataAttachments.PLAYER_HARMONY.get());

        // ----- HARMONY GAIN FOR UNDEAD -----
        if (victim instanceof Mob mob && mob.getType().is(HOSTILE_CUSTOM)) {
            harmony.modifyHarmony(player, 1);
        }

        // ----- HARMONY LOSS FOR KILLING LAST COW / PIG / SHEEP -----
        if (isFarmAnimal(victim)) {
            Level level = player.level();
            boolean lastNearby = isLastNearbyOfSameType(victim, level, 32);
            if (lastNearby) {
                harmony.modifyHarmony(player, -3);
            }
        }
    }

    @SubscribeEvent
    public static void onCropHarvest(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (player == null || player.level().isClientSide()) return;

        Level level = player.level();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();

        // Which crops count?
        if (!isCropBlock(state)) return;

        // CROP CHECK SETTINGS ---
        int radius = 32; // the area to consider as "the patch"
        int totalCrops = 0;
        int cropsLeft = 0;

        // Search the area around the crop
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    cursor.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);

                    BlockState other = level.getBlockState(cursor);

                    if (isCropBlock(other)) {
                        totalCrops++;
                        // Skip counting the crop being broken
                        if (!cursor.equals(pos)) {
                            cropsLeft++;
                        }
                    }
                }
            }
        }

        if (totalCrops < 3) return; // ignore tiny 1–2 crop rings (no penalty)

        float percentageLeft = (float) cropsLeft / (float) totalCrops;

        if (percentageLeft < 0.5f) {
            HarmonyManager harmony = player.getData(ModDataAttachments.PLAYER_HARMONY.get());
            harmony.modifyHarmony(player, -1);
            player.sendSystemMessage(
                    Component.literal("You harvested too aggressively. Harmony -1")
            );
        }
    }

    private static boolean isFarmAnimal(LivingEntity entity) {
        return entity.getType() == EntityType.COW
                || entity.getType() == EntityType.SHEEP
                || entity.getType() == EntityType.PIG;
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

}
