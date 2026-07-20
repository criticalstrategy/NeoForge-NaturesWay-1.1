package net.criticalstrategy.natureswaymod.client;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class CraftingOverlay {

    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 10;
    private static final int Y_OFFSET = 190;

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null) return;

        CraftingProgress.HoldProgress progressInfo = CraftingProgress.HOLDING_PROGRESS.get(player);
        if (progressInfo == null) return;

        float fraction = progressInfo.progress / (float) progressInfo.duration;

        GuiGraphics graphics = event.getGuiGraphics();

        int screenWidth = mc.getWindow().getGuiScaledWidth();

        int x = (screenWidth - BAR_WIDTH) / 2;
        int y = Y_OFFSET;

        // Draw background
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF555555);

        // Draw progress (green)
        graphics.fill(x, y, x + (int) (BAR_WIDTH * fraction), y + BAR_HEIGHT, 0xFF00FF00);

    }
}