package net.criticalstrategy.natureswaymod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.criticalstrategy.natureswaymod.event.ModHarmonyChunkTicker;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.minecraft.network.chat.Component;

import java.util.Map;

import static net.criticalstrategy.natureswaymod.event.ModHarmonyChunkTicker.calculateImpact;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("harmony")
                        .executes(context -> {
                            CommandSourceStack source = context.getSource();

                            if (!(source.getEntity() instanceof ServerPlayer player)) {
                                source.sendFailure(Component.literal("This command must be run by a player."));
                                return 0;
                            }

                            LevelChunk chunk = player.level().getChunkAt(player.blockPosition());
                            ModHarmonyAttachment harmony =
                                    chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

                            sendHarmonyInfo(source, chunk, harmony);
                            return 1;
                        })
                        .then(Commands.literal("set")
                                .then(Commands.argument("state", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .executes(context -> {
                                            CommandSourceStack source = context.getSource();
                                            if (!(source.getEntity() instanceof ServerPlayer player)) {
                                                source.sendFailure(Component.literal("This command must be run by a player."));
                                                return 0;
                                            }
                                            
                                            String stateArg = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "state");
                                            ModHarmonyAttachment.State newState;
                                            try {
                                                newState = ModHarmonyAttachment.State.valueOf(stateArg.toUpperCase());
                                            } catch (IllegalArgumentException e) {
                                                source.sendFailure(Component.literal("Invalid state. Must be one of: sacred, flourishing, resting, disturbed, dead"));
                                                return 0;
                                            }
                                            
                                            LevelChunk chunk = player.level().getChunkAt(player.blockPosition());
                                            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                                            harmony.currentState = newState;
                                            
                                            // Explicitly set the data again to mark it dirty/trigger sync
                                            chunk.setData(ModDataAttachments.CHUNK_HARMONY.get(), harmony);
                                            
                                            source.sendSuccess(() -> Component.literal("Set chunk harmony state to: " + newState.name()), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("modifier")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("mod", com.mojang.brigadier.arguments.StringArgumentType.word())
                                                .executes(context -> {
                                                    CommandSourceStack source = context.getSource();
                                                    if (!(source.getEntity() instanceof ServerPlayer player)) {
                                                        source.sendFailure(Component.literal("This command must be run by a player."));
                                                        return 0;
                                                    }
                                                    String mod = com.mojang.brigadier.arguments.StringArgumentType.getString(context, "mod");
                                                    LevelChunk chunk = player.level().getChunkAt(player.blockPosition());
                                                    ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                                                    if (harmony == null) return 0;
                                                    long gameTime = player.level().getGameTime();
                                                    switch (mod) {
                                                        case "overkilled" -> harmony.recordEvent("overkilled", gameTime, true, 24000);
                                                        case "overharvested" -> harmony.recordEvent("overharvested", gameTime, true, 24000);
                                                        case "rotated" -> harmony.recordEvent("rotated", gameTime, true, 24000);
                                                        case "planted" -> harmony.recordEvent("planted", gameTime, true, 24000);
                                                        case "enemyKilled" -> harmony.recordEvent("enemyKilled", gameTime, false, 24000);
                                                        case "handcrafted" -> harmony.recordEvent("handcrafted", gameTime, false, 24000);
                                                        case "compostAdded" -> harmony.recordEvent("compostAdded", gameTime, false, 24000);
                                                        case "cleansed" -> harmony.recordEvent("cleansed", gameTime, false, 24000);
                                                        default -> {
                                                            source.sendFailure(Component.literal("Invalid modifier. Options: overkilled, overharvested, rotated, planted, enemyKilled, handcrafted, compostAdded, cleansed"));
                                                            return 0;
                                                        }
                                                    }
                                                    chunk.setData(ModDataAttachments.CHUNK_HARMONY.get(), harmony);
                                                    source.sendSuccess(() -> Component.literal("Added modifier: " + mod), true);
                                                    return 1;
                                                })
                                        )
                                )
                                .then(Commands.literal("clear")
                                        .executes(context -> {
                                            CommandSourceStack source = context.getSource();
                                            if (!(source.getEntity() instanceof ServerPlayer player)) {
                                                source.sendFailure(Component.literal("This command must be run by a player."));
                                                return 0;
                                            }
                                            LevelChunk chunk = player.level().getChunkAt(player.blockPosition());
                                            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                                            if (harmony != null) {
                                                harmony.clearModifiers();
                                                chunk.setData(ModDataAttachments.CHUNK_HARMONY.get(), harmony);
                                                source.sendSuccess(() -> Component.literal("Cleared all active modifiers."), true);
                                            }
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("value")
                                .then(Commands.argument("val", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(-100.0f, 100.0f))
                                        .executes(context -> {
                                            CommandSourceStack source = context.getSource();
                                            if (!(source.getEntity() instanceof ServerPlayer player)) {
                                                source.sendFailure(Component.literal("This command must be run by a player."));
                                                return 0;
                                            }
                                            float val = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(context, "val");
                                            LevelChunk chunk = player.level().getChunkAt(player.blockPosition());
                                            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
                                            if (harmony != null) {
                                                harmony.progress = val;
                                                chunk.setData(ModDataAttachments.CHUNK_HARMONY.get(), harmony);
                                                source.sendSuccess(() -> Component.literal("Set chunk harmony progress to: " + val), true);
                                            }
                                            return 1;
                                        })
                                )
                        )
        );
    }

    private static void sendHarmonyInfo(
            CommandSourceStack source,
            LevelChunk chunk,
            ModHarmonyAttachment harmony
    ) {
        ModHarmonyChunkTicker.ImpactBreakdown impact = calculateImpact(harmony);

        source.sendSystemMessage(Component.literal(
                "§6=== Nature's Way: Harmony Telemetry for Chunk " + chunk.getPos() + " ==="
        ));

        source.sendSystemMessage(Component.literal(
                "§eState: §f" + harmony.currentState.name() + " §7(Vulnerability: " + String.format("%.2f", harmony.getDamageVulnerability()) + ", Healing Receptivity: " + String.format("%.2f", harmony.getHealingReceptivity()) + ")"
        ));

        source.sendSystemMessage(Component.literal(
                "§eProgress: §f" + String.format("%.1f/100.0 (%.1f%%)", harmony.progress, harmony.progress)
        ));

        source.sendSystemMessage(Component.literal(
                "§eBiodiversity Multiplier: §a" + String.format("%.2fx", harmony.biodiversityMultiplier) +
                (harmony.threeSistersActive ? " §6[Three Sisters Polyculture ACTIVE]" : " §7[Standard]")
        ));

        long gameTime = source.getLevel().getGameTime();
        long ticksSinceReciprocity = gameTime - harmony.lastReciprocityTime;
        source.sendSystemMessage(Component.literal(
                "§eHuman Reciprocity: §f" + (harmony.lastReciprocityTime == 0 ? "None Recorded" : (ticksSinceReciprocity / 20) + "s ago") +
                (ticksSinceReciprocity > 24000 ? " §c(Neglect Drift Active)" : " §a(Attuned)")
        ));

        source.sendSystemMessage(Component.literal(
                "§eActive Memory Events (" + harmony.activeEvents.size() + " active):"
        ));

        if (harmony.activeEvents.isEmpty()) {
            source.sendSystemMessage(Component.literal(
                    "  §7(No recent disturbances or honorable actions)"
            ));
        } else {
            for (Map.Entry<String, Float> entry : impact.contributions().entrySet()) {
                String color = entry.getValue() >= 0 ? "§a" : "§c";
                source.sendSystemMessage(Component.literal(
                        "  • " + entry.getKey() + ": " + color +
                                String.format("%+.6f", entry.getValue())
                ));
            }
        }

        source.sendSystemMessage(Component.literal(
                "§6Net Impact per Tick: §f" +
                        String.format("%+.6f", impact.netImpact())
        ));
    }
}