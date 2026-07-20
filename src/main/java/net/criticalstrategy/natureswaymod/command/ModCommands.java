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
        );
    }

    private static void sendHarmonyInfo(
            CommandSourceStack source,
            LevelChunk chunk,
            ModHarmonyAttachment harmony
    ) {
        ModHarmonyChunkTicker.ImpactBreakdown impact = calculateImpact(harmony);

        source.sendSystemMessage(Component.literal(
                "Harmony Report for Chunk " + chunk.getPos()
        ));

        source.sendSystemMessage(Component.literal(
                "State: " + harmony.currentState.name()
        ));

        source.sendSystemMessage(Component.literal(
                "Progress: " + String.format("%.2f", harmony.progress)
        ));

        source.sendSystemMessage(Component.literal(
                "Resistance: " + String.format("%.2f", harmony.getResistance())
        ));

        source.sendSystemMessage(Component.literal(
                "Active Modifiers:"
        ));

        if (impact.contributions().isEmpty()) {
            source.sendSystemMessage(Component.literal(
                    "  (none)"
            ));
        } else {
            for (Map.Entry<String, Float> entry : impact.contributions().entrySet()) {
                source.sendSystemMessage(Component.literal(
                        "  • " + entry.getKey() + ": " +
                                String.format("%+.3f", entry.getValue())
                ));
            }
        }

        source.sendSystemMessage(Component.literal(
                "Net Impact per Harmony Tick: " +
                        String.format("%+.3f", impact.netImpact())
        ));
    }
}