/**

package net.criticalstrategy.natureswaymod.client;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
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

        ModHarmonyAttachment harmony = player.getData(ModDataAttachments.PLAYER_HARMONY.get());
        int harmonyValue = harmony.getHarmony();

        GuiGraphics graphics = event.getGuiGraphics();

        int screenWidth = mc.getWindow().getGuiScaledWidth();
        int screenHeight = mc.getWindow().getGuiScaledHeight();
        int x = screenWidth - BAR_WIDTH - X_OFFSET;
        int yBottom = screenHeight - 30;
        int yTop = yBottom - BAR_HEIGHT;

        int yMiddle = yTop + BAR_HEIGHT / 2;

        // Draw static background halves
        graphics.fill(x, yTop, x + BAR_WIDTH, yMiddle, 0xFF006600); // dark green top
        graphics.fill(x, yMiddle, x + BAR_WIDTH, yBottom, 0xFF660000); // dark red bottom

        // Draw positive harmony (lighter green overlay on top half)
        if (harmonyValue > 0) {
            int filledHeight = Math.max(1, Math.min((int) ((harmonyValue / (float) MAX_HARMONY) * (BAR_HEIGHT / 2)), BAR_HEIGHT / 2));
            graphics.fill(x, yMiddle - filledHeight, x + BAR_WIDTH, yMiddle, 0xFF00FF00); // bright green
        }
        // Draw negative harmony (lighter red overlay on bottom half)
        else if (harmonyValue < 0) {
            int filledHeight = Math.max(1, Math.min((int) ((-harmonyValue / (float) MAX_HARMONY) * (BAR_HEIGHT / 2)), BAR_HEIGHT / 2));
            graphics.fill(x, yMiddle, x + BAR_WIDTH, yMiddle + filledHeight, 0xFFFF5555); // bright red
        }

        // Draw harmony value text
        graphics.drawString(mc.font, Component.literal(String.valueOf(harmonyValue)),
                x, yBottom + 10, 0xFFFFFFFF);
    }
}
 **/