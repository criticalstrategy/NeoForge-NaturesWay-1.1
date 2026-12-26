package net.criticalstrategy.natureswaymod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;

public class ModHarmonyAttachment {
    // Deep memory
    public long lastDamageTime = 0;
    public long lastReciprocityTime = 0;
    public int damageCount = 0;
    public float restorationMultiplier = 1f;
    public float biodiversityMultiplier = 1f;
    public boolean threeSistersActive = false;

    // State machine
    public enum State { DEAD, DISTURBED, RESTING, FLOURISHING, SACRED }
    public State currentState = State.RESTING;
    public float progress = 0f;

    // Short-term memory
    public Map<String, Integer> activeEvents = new HashMap<>();
    
    // Planted trees memory
    public Set<BlockPos> plantedTreePositions = new HashSet<>();

    public Collection<Map<String, Integer>> getImpactMaps() {
        return List.of(activeEvents);
    }
    
    public ModHarmonyAttachment() {}

    public void recordEvent(String eventId, long gameTime, boolean countsAsDamage, int duration) {
        if (countsAsDamage) {
            this.lastDamageTime = gameTime;
            this.damageCount++;
        } else {
            this.lastReciprocityTime = gameTime;
        }
        this.activeEvents.merge(eventId, duration, Math::max);
    }

    public void recordReciprocity(long gameTime) {
        this.lastReciprocityTime = gameTime;
    }
    
    public void cancelEvent(String eventId) {
        this.activeEvents.remove(eventId);
    }
    
    public void clearModifiers() {
        this.activeEvents.clear();
    }

    public float getDamageVulnerability() {
        return switch (currentState) {
            case SACRED      -> 0.4f;  // very resilient against damage/disturbance
            case FLOURISHING -> 0.6f;
            case RESTING     -> 1.0f;
            case DISTURBED   -> 1.3f;
            case DEAD        -> 1.6f;  // collapses easily under disturbance
        };
    }

    public float getHealingReceptivity() {
        return switch (currentState) {
            case SACRED      -> 1.0f;  // fully open and attuned
            case FLOURISHING -> 1.0f;
            case RESTING     -> 1.0f;
            case DISTURBED   -> 0.8f;  // damaged root/fungal channels
            case DEAD        -> 0.5f;  // severely degraded; requires patient, sustained stewardship
        };
    }

    public float getResistance() {
        return getDamageVulnerability();
    }

    public static final MapCodec<ModHarmonyAttachment> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.LONG.optionalFieldOf("lastDamageTime", 0L).forGetter(data -> data.lastDamageTime),
                    Codec.LONG.optionalFieldOf("lastReciprocityTime", 0L).forGetter(data -> data.lastReciprocityTime),
                    Codec.INT.optionalFieldOf("damageCount", 0).forGetter(data -> data.damageCount),
                    Codec.FLOAT.optionalFieldOf("restorationMultiplier", 1f).forGetter(data -> data.restorationMultiplier),
                    Codec.FLOAT.optionalFieldOf("biodiversityMultiplier", 1f).forGetter(data -> data.biodiversityMultiplier),
                    Codec.BOOL.optionalFieldOf("threeSistersActive", false).forGetter(data -> data.threeSistersActive),
                    Codec.STRING.optionalFieldOf("currentState", State.RESTING.name()).forGetter(data -> data.currentState.name()),
                    Codec.FLOAT.optionalFieldOf("progress", 0f).forGetter(data -> data.progress),
                    Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("activeEvents", new HashMap<>()).forGetter(data -> data.activeEvents),
                    Codec.list(BlockPos.CODEC).xmap(l -> (Set<BlockPos>) new HashSet<>(l), s -> new ArrayList<>(s)).optionalFieldOf("plantedTreePositions", new HashSet<>()).forGetter(data -> data.plantedTreePositions)
            ).apply(instance, (lastDamageTime, lastReciprocityTime, damageCount, restorationMultiplier, biodiversityMultiplier, threeSistersActive, currentStateStr, progress, activeEvents, plantedTreePositions) -> {
                ModHarmonyAttachment data = new ModHarmonyAttachment();
                data.lastDamageTime = lastDamageTime;
                data.lastReciprocityTime = lastReciprocityTime;
                data.damageCount = damageCount;
                data.restorationMultiplier = restorationMultiplier;
                data.biodiversityMultiplier = biodiversityMultiplier;
                data.threeSistersActive = threeSistersActive;
                try {
                    data.currentState = State.valueOf(currentStateStr);
                } catch (Exception e) {
                    data.currentState = State.RESTING;
                }
                data.progress = progress;
                data.activeEvents = new HashMap<>(activeEvents);
                data.plantedTreePositions = plantedTreePositions;
                return data;
            })
    );
}
