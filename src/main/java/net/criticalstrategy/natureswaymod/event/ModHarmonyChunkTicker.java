package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.criticalstrategy.natureswaymod.world.ModChunkGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Iterator;
import java.util.LinkedHashMap;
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

        ImpactBreakdown impact = calculateImpact(harmony);
        if (impact.netImpact() == 0f) return;

        float resistance = harmony.getResistance();

        harmony.progress += impact.netImpact() * resistance * harmony.restorationMultiplier;

        // --- Handle state transitions ---
        if (harmony.progress >= 1f) {
            harmony.progress = 0f;
            advanceState(harmony);
        } else if (harmony.progress <= -1f) {
            harmony.progress = 0f;
            degradeState(harmony);
        }

        // --- Decay short-term event memories ---
        decayMap(harmony.recentOverharvest);
        decayMap(harmony.recentOverkill);
        decayMap(harmony.recentRotation);
        decayMap(harmony.recentPlanted);
        decayMap(harmony.itemHandcrafted);
        decayMap(harmony.enemyKilled);

        // Mark chunk as needing save
        chunk.setUnsaved(true);
    }

    private static float getEventWeight(String event) {
        return switch (event) {
            // Positive events
            case "compostAdded" -> 0.03f;
            case "rotated", "planted", "enemyKilled", "handcrafted" -> 0.02f;

            // Negative events
            case "overharvested" -> -0.04f;
            case "overkilled" -> -0.06f;

            default -> 0f;
        };
    }

    public record ImpactBreakdown(
            float netImpact,
            Map<String, Float> contributions
    ) {}

    public static ImpactBreakdown calculateImpact(ModHarmonyAttachment harmony) {
        float net = 0f;
        Map<String, Float> contributions = new LinkedHashMap<>();

        for (Map<String, Integer> map : harmony.getImpactMaps()) {
            net += accumulate(contributions, map);
        }

        return new ImpactBreakdown(net, contributions);
    }

    private static float accumulate(
            Map<String, Float> contributions,
            Map<String, Integer> source
    ) {
        float sum = 0f;

        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            String key = entry.getKey();
            float weight = getEventWeight(key);

            sum += weight;
            contributions.merge(key, weight, Float::sum);
        }

        return sum;
    }


    private static float applyMap(Map<String, Integer> map) {
        float impact = 0f;
        for (String key : map.keySet()) {
            impact += getEventWeight(key);
        }
        return impact;
    }
    private static void advanceState(ModHarmonyAttachment harmony) {
        switch (harmony.currentState) {
            case DEAD -> harmony.currentState = ModHarmonyAttachment.State.DISTURBED;
            case DISTURBED -> harmony.currentState = ModHarmonyAttachment.State.RESTING;
            case RESTING -> harmony.currentState = ModHarmonyAttachment.State.FLOURISHING;
            case FLOURISHING -> harmony.currentState = ModHarmonyAttachment.State.SACRED;
            case SACRED -> {} // Already max
        }
    }

    private static void degradeState(ModHarmonyAttachment harmony) {
        switch (harmony.currentState) {
            case SACRED -> harmony.currentState = ModHarmonyAttachment.State.FLOURISHING;
            case FLOURISHING -> harmony.currentState = ModHarmonyAttachment.State.RESTING;
            case RESTING -> harmony.currentState = ModHarmonyAttachment.State.DISTURBED;
            case DISTURBED -> harmony.currentState = ModHarmonyAttachment.State.DEAD;
            case DEAD -> {} // Already lowest
        }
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
