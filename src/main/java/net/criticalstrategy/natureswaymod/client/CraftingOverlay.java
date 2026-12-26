package net.criticalstrategy.natureswaymod.client;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

@EventBusSubscriber(modid = NaturesWayMod.MODID, value = Dist.CLIENT)
public class CraftingOverlay {

    private static final int BAR_WIDTH = 120;
    private static final int BAR_HEIGHT = 8;
    private static final int Y_OFFSET = 185;
    private static int clientHarvestTicks = 0;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (mc.options.keyUse.isDown() && mc.player.getMainHandItem().isEmpty() && mc.hitResult instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
            net.minecraft.core.BlockPos pos = blockHit.getBlockPos();
            BlockState state = mc.level.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                clientHarvestTicks++;
                CraftingProgress.HOLDING_PROGRESS.put(
                        mc.player,
                        new CraftingProgress.HoldProgress(ItemStack.EMPTY, clientHarvestTicks, 200, "Gentle Harvest...")
                );
                return;
            }
        }

        clientHarvestTicks = 0;
        CraftingProgress.HoldProgress current = CraftingProgress.HOLDING_PROGRESS.get(mc.player);
        if (current != null && "Gentle Harvest...".equals(current.label)) {
            CraftingProgress.HOLDING_PROGRESS.remove(mc.player);
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null) return;

        CraftingProgress.HoldProgress progressInfo = CraftingProgress.HOLDING_PROGRESS.get(player);
        if (progressInfo == null) return;

        float fraction = Math.min(1.0f, progressInfo.progress / (float) progressInfo.duration);

        var graphics = event.getGuiGraphics();

        int screenWidth = mc.getWindow().getGuiScaledWidth();

        int x = (screenWidth - BAR_WIDTH) / 2;
        int y = Y_OFFSET;

        // Draw shadow background
        graphics.fill(x - 2, y - 2, x + BAR_WIDTH + 2, y + BAR_HEIGHT + 2, 0xAA000000);
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, 0xFF333333);

        // Draw progress (lush nature green)
        graphics.fill(x, y, x + (int) (BAR_WIDTH * fraction), y + BAR_HEIGHT, 0xFF55DD55);
    }
}