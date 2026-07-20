package net.criticalstrategy.natureswaymod.client;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModOverlay {

    private static final int MAX_HARMONY = 100; // adjust as needed
    private static final int BAR_HEIGHT = 100;  // total height of the bar
    private static final int BAR_WIDTH = 6;     // width of the vertical bar
    private static final int X_OFFSET = 10;     // pixels from right edge
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) return;

        int harmony = player.getData(ModDataAttachments.PLAYER_HARMONY);

        GuiGraphics graphics = event.getGuiGraphics();

        // Calculate bar width
        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();

        // Right-side X coordinate
        int x = screenWidth - BAR_WIDTH - X_OFFSET;
        // Bottom of the bar
        int yBottom = screenHeight - 30; // adjust to be above hotbar

        // Calculate filled height
        int filledHeight = (int) ((harmony / (float) MAX_HARMONY) * BAR_HEIGHT);

        int yTop = yBottom - BAR_HEIGHT; // top of the bar

        // Draw background bar (dark gray) 0xFF555555
        graphics.fill(x, yTop, x + BAR_WIDTH, yBottom, 0xFF555555);

        // Draw filled harmony (green)
        graphics.fill(x, yBottom - filledHeight, x + BAR_WIDTH, yBottom, 0xFF00FF00);

        // Optional: draw number next to the bar
        graphics.drawString(mc.font, Component.literal(String.valueOf(harmony)),
                x, yBottom + 10, 0xFFFFFFFF);
    }
}