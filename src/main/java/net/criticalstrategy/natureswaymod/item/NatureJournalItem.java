package net.criticalstrategy.natureswaymod.item;

import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class NatureJournalItem extends Item {
    public NatureJournalItem(Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            LevelChunk chunk = level.getChunkAt(player.blockPosition());
            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

            if (harmony != null) {
                player.sendSystemMessage(Component.literal("§6§lNATURE JOURNAL ENTRY"));
                player.sendSystemMessage(Component.literal(""));
                
                // Chunk Harmony
                String stateColor = switch (harmony.currentState) {
                    case SACRED -> "§b§lSACRED";
                    case FLOURISHING -> "§a§lFLOURISHING";
                    case RESTING -> "§e§lRESTING";
                    case DISTURBED -> "§6§lDISTURBED";
                    case DEAD -> "§c§lDEAD";
                };
                player.sendSystemMessage(Component.literal("§eHarmony Level: " + stateColor));
                player.sendSystemMessage(Component.literal(String.format("§eHarmony Progress: §f%.1f / 100", harmony.progress)));
                
                // Polyculture & Biodiversity
                player.sendSystemMessage(Component.literal(String.format("§eDiversity Multiplier: §a%.2fx", harmony.biodiversityMultiplier)));
                
                // Reciprocity Memory
                long gameTime = level.getGameTime();
                long ticksAgo = gameTime - harmony.lastReciprocityTime;
                String recStatus = harmony.lastReciprocityTime == 0 
                        ? "§cNone Recorded (Neglect Drift Active)"
                        : (ticksAgo > 24000 ? "§eNeglected (" + (ticksAgo / 20) + "s ago - Rest Drift)" : "§aActive (" + (ticksAgo / 20) + "s ago)");
                player.sendSystemMessage(Component.literal("§eHuman Reciprocity: " + recStatus));
                
                // Active Events Memory
                player.sendSystemMessage(Component.literal("§eRecent Ecological Interactions (" + harmony.activeEvents.size() + " active):"));
                float rawEventNet = 0f;
                if (harmony.activeEvents.isEmpty()) {
                    player.sendSystemMessage(Component.literal("  §7- The land is calm; no disturbances or rituals recorded."));
                } else {
                    for (var event : harmony.activeEvents.entrySet()) {
                        String key = event.getKey();
                        int ticksLeft = event.getValue();
                        float weight = net.criticalstrategy.natureswaymod.event.ModHarmonyChunkTicker.getEventWeight(key);
                        rawEventNet += weight;
                        
                        boolean isDisturbance = weight < 0;
                        String prefix = isDisturbance ? "§c[Disturbance] " : "§a[Reciprocity] ";
                        String weightStr = String.format(weight > 0 ? "+%.6f" : "%.6f", weight);
                        
                        int secondsLeft = ticksLeft / 20;
                        String timeString = secondsLeft >= 60 ? (secondsLeft / 60) + "m " + (secondsLeft % 60) + "s" : secondsLeft + "s";
                        player.sendSystemMessage(Component.literal("  " + prefix + "§f" + key + " §7(" + weightStr + " | decay: " + timeString + ")"));
                    }
                }
                
                // Harmony Flux Breakdown (Option D)
                boolean isPositive = rawEventNet >= 0;
                float stateMultiplier = isPositive ? harmony.getHealingReceptivity() : harmony.getDamageVulnerability();
                float bioMultiplier = rawEventNet > 0 ? harmony.biodiversityMultiplier : 1.0f;
                float effectiveEventNet = rawEventNet * stateMultiplier * harmony.restorationMultiplier * bioMultiplier;
                String eventStr = String.format(effectiveEventNet > 0 ? "+%.6f" : "%.6f", effectiveEventNet);
                player.sendSystemMessage(Component.literal("  §eEvents Impact / tick: " + (effectiveEventNet > 0 ? "§a" : (effectiveEventNet < 0 ? "§c" : "§7")) + eventStr));

                float diffusionFlow = net.criticalstrategy.natureswaymod.event.ModHarmonyChunkTicker.calculateDiffusionFlow(level, chunk, harmony);
                String diffStr = String.format(diffusionFlow > 0 ? "+%.6f" : "%.6f", diffusionFlow);
                player.sendSystemMessage(Component.literal("  §eLandscape Diffusion / tick: " + (diffusionFlow > 0 ? "§a" : (diffusionFlow < 0 ? "§c" : "§7")) + diffStr));

                float drift = 0f;
                if ((harmony.currentState == ModHarmonyAttachment.State.SACRED || harmony.currentState == ModHarmonyAttachment.State.FLOURISHING)
                        && (harmony.lastReciprocityTime > 0 && gameTime - harmony.lastReciprocityTime > 24000L)) {
                    float driftRate = harmony.currentState == ModHarmonyAttachment.State.SACRED ? -0.0025f : -0.001f;
                    drift = driftRate * harmony.getDamageVulnerability();
                    String driftStr = String.format("%.6f", drift);
                    player.sendSystemMessage(Component.literal("  §cNeglect Drift / tick: " + driftStr));
                }

                float totalCycleNet = effectiveEventNet + diffusionFlow + drift;
                String cycleStr = String.format(totalCycleNet > 0 ? "+%.6f" : "%.6f", totalCycleNet);
                player.sendSystemMessage(Component.literal("  §6§lNet Progress / tick: " + (totalCycleNet > 0 ? "§a" : (totalCycleNet < 0 ? "§c" : "§7")) + cycleStr));
                

            } else {
                player.sendSystemMessage(Component.literal("§cNo harmony data available for this chunk."));
            }
        }
        
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

}
