package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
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
            ResourceLocation.fromNamespaceAndPath("natureswaymod", "hostile_custom")    );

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
        if (victim instanceof Mob mob && mob.getType().is(HOSTILE_CUSTOM)) {

            // Record a normal hostile kill (neutral / mildly positive)
            harmony.recordEnemyKilled(level.getGameTime());
            chunk.setUnsaved(true);
            return;
        }

        // ----- OVERKILL (last nearby of its kind) -----
        if (isFarmAnimal(victim)) {
            boolean lastNearby = isLastNearbyOfSameType(victim, level, 32);

            if (lastNearby) {
                // Record excessive killing
                harmony.recordOverkill(level.getGameTime());
                chunk.setUnsaved(true);
            }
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
