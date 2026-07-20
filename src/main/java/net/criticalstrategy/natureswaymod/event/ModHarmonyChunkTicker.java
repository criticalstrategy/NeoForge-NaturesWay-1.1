package net.criticalstrategy.natureswaymod.world;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Iterator;
import java.util.Map;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModHarmonyChunkTicker {

    private static final int INTERVAL = 200; // 10 seconds at 20 tps


    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (level.isClientSide()) return;
        if (!event.hasTime()) return;
        if (level.getGameTime() % INTERVAL != 0) return;

        for (LevelChunk chunk : ModChunkGetter.getActiveChunks()) {
            if (chunk.getLevel() != level) continue;

            var harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony == null) continue;

            tickHarmonyChunk(level, chunk, harmony);
            chunk.setUnsaved(true);
        }
    }

    private static void tickHarmonyChunk(Level level, LevelChunk chunk, ModHarmonyAttachment harmony) {
        // --- Decay short-term memory ---
        decayMap(harmony.recentKills);
        decayMap(harmony.recentHarvests);

        // --- Advance progress based on restorationMultiplier ---
        switch (harmony.currentState) {
            case DISTURBED -> {
                harmony.progress += 0.01f * harmony.restorationMultiplier;
                if (harmony.progress >= 1f) {
                    harmony.progress = 0f;
                    harmony.currentState = ModHarmonyAttachment.State.RESTING;
                }
            }
            case RESTING -> {
                harmony.progress += 0.005f * harmony.restorationMultiplier;
                if (harmony.progress >= 1f) {
                    harmony.progress = 0f;
                    harmony.currentState = ModHarmonyAttachment.State.RECOVERING;
                }
            }
            case RECOVERING -> {
                harmony.progress += 0.002f * harmony.restorationMultiplier;
                if (harmony.progress >= 1f) {
                    harmony.progress = 0f;
                    harmony.currentState = ModHarmonyAttachment.State.THRIVING;
                }
            }
            case THRIVING -> {
                // Thriving chunks can optionally reinforce neighbors
                facilitateNeighbors(level, chunk);
            }
        }

        chunk.setUnsaved(true);
    }

    private static void decayMap(Map<String, Integer> map) {
        Iterator<Map.Entry<String, Integer>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Integer> entry = iterator.next();
            int value = entry.getValue() - 1;
            if (value <= 0) iterator.remove();
            else entry.setValue(value);
        }
    }

    private static void facilitateNeighbors(Level level, LevelChunk chunk) {
        // Optional: implement adjacency facilitation
        // Example: reduce restoration difficulty of neighboring chunks
    }
}
