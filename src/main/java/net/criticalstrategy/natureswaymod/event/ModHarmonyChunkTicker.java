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
import java.util.HashMap;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModHarmonyChunkTicker {

    private static final int INTERVAL = 1; // 1 tick

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        Level level = event.getLevel();
        if (level.isClientSide())
            return;
        if (!event.hasTime())
            return;
        if (level.getGameTime() % INTERVAL != 0)
            return;

        for (LevelChunk chunk : ModChunkGetter.getActiveChunks()) {
            if (chunk.getLevel() != level)
                continue;

            var harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null) {
                tickHarmonyChunk(level, chunk, harmony);
            }

            var soil = chunk.getData(ModDataAttachments.SOIL_ROTATION.get());
            if (soil != null) {
                tickSoilMemory(level, chunk, soil);
            }
        }
    }

    private static void tickSoilMemory(Level level, LevelChunk chunk,
            net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment soil) {
        Iterator<Map.Entry<net.minecraft.core.BlockPos, net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment.BlockSoilData>> it = soil
                .getAllBlockData().entrySet().iterator();
        boolean changed = false;
        while (it.hasNext()) {
            Map.Entry<net.minecraft.core.BlockPos, net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment.BlockSoilData> entry = it
                    .next();
            net.minecraft.core.BlockPos pos = entry.getKey();
            net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment.BlockSoilData data = entry
                    .getValue();

            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
            if (state.is(net.minecraft.world.level.block.Blocks.DIRT)
                    || state.is(net.minecraft.world.level.block.Blocks.FARMLAND)) {
                net.minecraft.world.level.block.state.BlockState above = level.getBlockState(pos.above());
                if (above.isAir() || above.canBeReplaced()) {
                    // Barren land depletes vitality slowly, but halts at 20 to prevent deserts
                    // forming naturally
                    if (data.getVitality() > 20f) {
                        data.setVitality(data.getVitality() - 0.005f);
                        changed = true;
                    }
                }

                if (data.getVitality() <= 0) {
                    // Convert to Coarse Dirt or Sand
                    level.setBlockAndUpdate(pos,
                            level.getRandom().nextBoolean()
                                    ? net.minecraft.world.level.block.Blocks.COARSE_DIRT.defaultBlockState()
                                    : net.minecraft.world.level.block.Blocks.SAND.defaultBlockState());
                    it.remove();
                    changed = true;
                }
            } else if (state.is(net.minecraft.world.level.block.Blocks.COARSE_DIRT)
                    || state.is(net.minecraft.world.level.block.Blocks.SAND)) {
                // Already degraded. Remove from tracking.
                it.remove();
                changed = true;
            } else if (!state.is(net.minecraft.tags.BlockTags.DIRT)) {
                // Not dirt/farmland, remove tracking.
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            chunk.markUnsaved();
        }
    }

    private static void tickHarmonyChunk(Level level, LevelChunk chunk, ModHarmonyAttachment harmony) {
        boolean changed = false;

        // --- 1. Biodiversity & Polyculture Scan ---
        if (level.getGameTime() % 600 == 0) { // Scan every 30 seconds
            evaluateBiodiversity(level, chunk, harmony);
            changed = true;
        }

        // --- 2. Landscape Harmony Diffusion (Asymmetric 0.5% flow) ---
        float diffusionFlow = calculateDiffusionFlow(level, chunk, harmony);
        if (diffusionFlow != 0f) {
            harmony.progress += diffusionFlow;
            changed = true;
        }

        // --- 3. Continuous Reciprocity & Sacred Drift ---
        // If land is Sacred/Flourishing but abandoned/neglected (no reciprocity for 1
        // Minecraft Day), it drifts toward Resting
        long gameTime = level.getGameTime();
        if ((harmony.currentState == ModHarmonyAttachment.State.SACRED
                || harmony.currentState == ModHarmonyAttachment.State.FLOURISHING)
                && (harmony.lastReciprocityTime > 0 && gameTime - harmony.lastReciprocityTime > 24000L)) {
            float driftRate = harmony.currentState == ModHarmonyAttachment.State.SACRED ? -0.0025f : -0.001f;
            harmony.progress += driftRate * harmony.getDamageVulnerability();
            changed = true;
        }

        // --- 4. Short-term Memory Impact Calculation ---
        ImpactBreakdown impact = calculateImpact(harmony);
        if (impact.netImpact() != 0f) {
            boolean isPositive = impact.netImpact() > 0;
            float stateMultiplier = isPositive ? harmony.getHealingReceptivity() : harmony.getDamageVulnerability();
            float bioMultiplier = isPositive ? harmony.biodiversityMultiplier : 1.0f;
            harmony.progress += impact.netImpact() * stateMultiplier * harmony.restorationMultiplier * bioMultiplier;
            changed = true;
        }

        // --- 5. Handle State Transitions ---
        if (harmony.progress >= 100f) {
            harmony.progress = 0f;
            advanceState(harmony);
            changed = true;
        } else if (harmony.progress <= -100f) {
            harmony.progress = 0f;
            degradeState(harmony);
            changed = true;
        }

        // --- 6. Decay short-term event memories (-1 point per 10s) ---
        changed |= decayMap(harmony.activeEvents);

        // --- 7. Reactive DEAD Chunk World Hazards ---
        if (harmony.currentState == ModHarmonyAttachment.State.DEAD && level.getGameTime() % 200 == 0) {
            // Tree Fires in DEAD state
            if (level.getRandom().nextFloat() < 0.05f) { // 5% chance
                for (int i = 0; i < 20; i++) {
                    int x = chunk.getPos().getMinBlockX() + level.getRandom().nextInt(16);
                    int z = chunk.getPos().getMinBlockZ() + level.getRandom().nextInt(16);
                    int topY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x,
                            z);
                    net.minecraft.core.BlockPos topPos = new net.minecraft.core.BlockPos(x, topY - 1, z);
                    net.minecraft.world.level.block.state.BlockState topState = level.getBlockState(topPos);

                    if (topState.is(net.minecraft.tags.BlockTags.LOGS)
                            || topState.is(net.minecraft.tags.BlockTags.LEAVES)) {
                        net.minecraft.core.BlockPos above = topPos.above();
                        if (level.getBlockState(above).isAir() || level.getBlockState(above).canBeReplaced()) {
                            level.setBlockAndUpdate(above,
                                    net.minecraft.world.level.block.Blocks.FIRE.defaultBlockState());
                            break;
                        }
                    }
                }
            }

            // Crop Withering in DEAD state
            if (level.getRandom().nextFloat() < 0.03f) { // 3% chance
                for (int i = 0; i < 20; i++) {
                    int x = chunk.getPos().getMinBlockX() + level.getRandom().nextInt(16);
                    int z = chunk.getPos().getMinBlockZ() + level.getRandom().nextInt(16);
                    int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);

                    net.minecraft.core.BlockPos topPos = new net.minecraft.core.BlockPos(x, y - 1, z);
                    net.minecraft.world.level.block.state.BlockState topState = level.getBlockState(topPos);

                    if (topState.getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
                        level.destroyBlock(topPos, false);
                        level.setBlockAndUpdate(topPos,
                                net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState());
                        break;
                    }
                }
            }

            // Sapling Failure in DEAD state
            if (level.getRandom().nextFloat() < 0.04f) { // 4% chance
                for (int i = 0; i < 20; i++) {
                    int x = chunk.getPos().getMinBlockX() + level.getRandom().nextInt(16);
                    int z = chunk.getPos().getMinBlockZ() + level.getRandom().nextInt(16);
                    int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);

                    net.minecraft.core.BlockPos topPos = new net.minecraft.core.BlockPos(x, y - 1, z);
                    net.minecraft.world.level.block.state.BlockState topState = level.getBlockState(topPos);

                    if (topState.is(net.minecraft.tags.BlockTags.SAPLINGS)) {
                        level.setBlockAndUpdate(topPos,
                                net.minecraft.world.level.block.Blocks.DEAD_BUSH.defaultBlockState());
                        break;
                    }
                }
            }
        }

        // Mark chunk as needing save
        if (changed) {
            chunk.markUnsaved();
        }
    }

    private static void evaluateBiodiversity(Level level, LevelChunk chunk, ModHarmonyAttachment harmony) {
        Map<net.minecraft.world.level.block.Block, Integer> speciesCounts = new HashMap<>();
        int totalPlants = 0;

        for (int i = 0; i < 30; i++) {
            int x = chunk.getPos().getMinBlockX() + level.getRandom().nextInt(16);
            int z = chunk.getPos().getMinBlockZ() + level.getRandom().nextInt(16);
            int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z);
            net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y - 1, z);
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);

            if (state.getBlock() instanceof net.minecraft.world.level.block.CropBlock
                    || state.is(net.minecraft.tags.BlockTags.FLOWERS)
                    || state.is(net.minecraft.tags.BlockTags.SAPLINGS)) {
                speciesCounts.merge(state.getBlock(), 1, Integer::sum);
                totalPlants++;
            }
        }

        if (totalPlants >= 6) {
            double shannonIndex = 0.0;
            int maxSingleSpecies = 0;

            for (int count : speciesCounts.values()) {
                double p = (double) count / totalPlants;
                shannonIndex -= p * Math.log(p);
                if (count > maxSingleSpecies) {
                    maxSingleSpecies = count;
                }
            }

            // Polyculture bonus
            if (speciesCounts.size() >= 3 && shannonIndex >= 0.8) {
                harmony.biodiversityMultiplier = (float) Math.min(2.0, 1.0 + shannonIndex * 0.4);
            } else if ((double) maxSingleSpecies / totalPlants >= 0.85) {
                // Monoculture penalty
                harmony.biodiversityMultiplier = 0.5f;
                harmony.recordEvent("monoculture", level.getGameTime(), true, 24000);
            } else {
                harmony.biodiversityMultiplier = 1.0f;
            }
        } else {
            harmony.biodiversityMultiplier = 1.0f;
        }
    }

    public static float calculateDiffusionFlow(Level level, LevelChunk chunk, ModHarmonyAttachment harmony) {
        net.minecraft.world.level.ChunkPos pos = chunk.getPos();
        int[][] neighborOffsets = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

        float totalDiff = 0f;
        int loadedNeighbors = 0;
        float currentPotential = getPotentialValue(harmony);

        for (int[] offset : neighborOffsets) {
            int nx = pos.x() + offset[0];
            int nz = pos.z() + offset[1];
            if (level.hasChunk(nx, nz)) {
                LevelChunk neighborChunk = level.getChunk(nx, nz);
                ModHarmonyAttachment neighborHarmony = neighborChunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                if (neighborHarmony != null) {
                    float neighborPotential = getPotentialValue(neighborHarmony);
                    float diff = neighborPotential - currentPotential;

                    // Option A: Asymmetric diffusion & neutral buffer
                    // Neutral RESTING land does not drag down Flourishing or Sacred sanctuaries
                    if (diff < 0 && neighborHarmony.currentState == ModHarmonyAttachment.State.RESTING
                            && (harmony.currentState == ModHarmonyAttachment.State.FLOURISHING
                                    || harmony.currentState == ModHarmonyAttachment.State.SACRED)) {
                        diff = 0f;
                    }

                    totalDiff += diff;
                    loadedNeighbors++;
                }
            }
        }

        if (loadedNeighbors > 0) {
            float avgDiff = totalDiff / loadedNeighbors;
            // Diffusion flow scaled per tick (0.005f / 200)
            float diffusionMultiplier = avgDiff >= 0 ? harmony.getHealingReceptivity()
                    : harmony.getDamageVulnerability();
            return avgDiff * 0.000025f * diffusionMultiplier;
        }
        return 0f;
    }

    private static float getPotentialValue(ModHarmonyAttachment harmony) {
        float base = switch (harmony.currentState) {
            case SACRED -> 200.0f;
            case FLOURISHING -> 100.0f;
            case RESTING -> 0.0f;
            case DISTURBED -> -100.0f;
            case DEAD -> -200.0f;
        };
        return base + harmony.progress;
    }

    public static float getEventWeight(String event) {
        return switch (event) {
            // Positive events
            case "cleansed" -> 0.00875f;
            case "threeSisters" -> 0.00875f;
            case "honorableHarvest" -> 0.005f;
            case "permissionAsked" -> 0.00375f;
            case "giftOffered" -> 0.0075f;
            case "enemyKilled" -> 0.00625f;
            case "compostAdded", "rotated" -> 0.004175f;
            case "planted", "handcrafted", "cultivated" -> 0.002075f;
            case "reforested" -> 0.002975f;
            case "faunaCared" -> 0.010425f;

            // Negative events
            case "soilDisturbed", "overharvested" -> -0.004175f;
            case "lastOfItsKind" -> -0.01125f;
            case "monoculture" -> -0.005f;
            case "habitatDestroyed" -> -0.00625f;
            case "overkilled" -> -0.010425f;

            default -> 0f;
        };
    }

    public record ImpactBreakdown(
            float netImpact,
            Map<String, Float> contributions) {
    }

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
            Map<String, Integer> source) {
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
            case SACRED -> {
            } // Already max
        }
    }

    private static void degradeState(ModHarmonyAttachment harmony) {
        switch (harmony.currentState) {
            case SACRED -> harmony.currentState = ModHarmonyAttachment.State.FLOURISHING;
            case FLOURISHING -> harmony.currentState = ModHarmonyAttachment.State.RESTING;
            case RESTING -> harmony.currentState = ModHarmonyAttachment.State.DISTURBED;
            case DISTURBED -> harmony.currentState = ModHarmonyAttachment.State.DEAD;
            case DEAD -> {
            } // Already lowest
        }
    }

    private static boolean decayMap(Map<String, Integer> map) {
        if (map.isEmpty())
            return false;
        Iterator<Map.Entry<String, Integer>> iterator = map.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Integer> entry = iterator.next();
            int value = entry.getValue() - 1;
            if (value <= 0)
                iterator.remove();
            else
                entry.setValue(value);
        }
        return true;
    }
}
