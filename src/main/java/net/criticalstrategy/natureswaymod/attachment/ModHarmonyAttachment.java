package net.criticalstrategy.natureswaymod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModHarmonyAttachment {
    // Deep memory
    public long lastDamageTime = 0;
    public int damageCount = 0;
    public float restorationMultiplier = 1f;

    // State machine
    public enum State { DEAD, DISTURBED, RESTING, FLOURISHING, SACRED }
    public State currentState = State.RESTING;
    public float progress = 0f;

    // Short-term memory
    public Map<String, Integer> recentOverkill = new HashMap<>();
    public Map<String, Integer> recentOverharvest = new HashMap<>();
    public Map<String, Integer> recentRotation = new HashMap<>();
    public Map<String, Integer> recentPlanted = new HashMap<>();
    public Map<String, Integer> enemyKilled = new HashMap<>();
    public Map<String, Integer> itemHandcrafted = new HashMap<>();

    public Collection<Map<String, Integer>> getImpactMaps() {
        return List.of(
                recentOverharvest,
                recentOverkill,
                recentRotation,
                recentPlanted,
                itemHandcrafted,
                enemyKilled
        );
    }
    public ModHarmonyAttachment() {}

    public void recordOverkill(long gameTime) {
        this.lastDamageTime = gameTime;
        this.damageCount++;

        // Optional short-term memory
        this.recentOverkill.merge("overkilled", 100, Math::max);
    }

    public void recordOverharvest(long gameTime) {
        this.lastDamageTime = gameTime;
        this.damageCount++;

        // Optional short-term memory
        this.recentOverharvest.merge("overharvested", 60, Math::max);
    }

    public void recordRotation(long gameTime) {
        this.lastDamageTime = gameTime;
        this.damageCount++;

        // Optional short-term memory
        this.recentRotation.merge("rotated", 10, Math::max);
    }

    public void recordPlanted(long gameTime) {
        this.lastDamageTime = gameTime;
        this.damageCount++;

        // Optional short-term memory
        this.recentPlanted.merge("planted", 10, Math::max);
    }
    public void recordEnemyKilled(long gameTime) {
        this.lastDamageTime = gameTime;

        // Optional short-term memory
        this.enemyKilled.merge("enemykilled", 200, Math::max);
    }

    public void recordHandcrafted(long gameTime) {
        this.lastDamageTime = gameTime;

        // Optional short-term memory
        this.itemHandcrafted.merge("handcrafted", 60, Math::max);
    }

    public float getResistance() {
        return switch (currentState) {
            case SACRED      -> 0.4f;  // very resilient
            case FLOURISHING -> 0.6f;
            case RESTING     -> 1.0f;
            case DISTURBED   -> 1.3f;
            case DEAD        -> 1.6f;  // collapses easily
        };
    }

    public static final Codec<ModHarmonyAttachment> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.LONG.fieldOf("lastDamageTime").forGetter(data -> data.lastDamageTime),
                    Codec.INT.fieldOf("damageCount").forGetter(data -> data.damageCount),
                    Codec.FLOAT.fieldOf("restorationMultiplier").forGetter(data -> data.restorationMultiplier),
                    Codec.STRING.fieldOf("currentState").forGetter(data -> data.currentState.name()),
                    Codec.FLOAT.fieldOf("progress").forGetter(data -> data.progress)
                    // If you want to include maps here, you can add them later with Codec.unboundedMap(...)
            ).apply(instance, (lastDamageTime, damageCount, restorationMultiplier, currentStateStr, progress) -> {
                ModHarmonyAttachment data = new ModHarmonyAttachment();
                data.lastDamageTime = lastDamageTime;
                data.damageCount = damageCount;
                data.restorationMultiplier = restorationMultiplier;
                data.currentState = State.valueOf(currentStateStr);
                data.progress = progress;
                return data;
            })
    );
}
