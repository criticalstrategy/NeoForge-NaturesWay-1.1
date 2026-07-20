package net.criticalstrategy.natureswaymod.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.minecraft.network.chat.Component;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModCommands {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("harmony")
                        .executes(context -> {
                            CommandSourceStack source = context.getSource();

                            // Only players have harmony
                            if (!(source.getEntity() instanceof ServerPlayer player)) {
                                source.sendFailure(Component.literal("Only players can use this command."));
                                return 0;
                            }

                            int value = player.getData(ModDataAttachments.PLAYER_HARMONY);

                            player.sendSystemMessage(
                                    Component.literal("Your current harmony is: " + value)
                            );

                            return 1;
                        })
        );
    }
}