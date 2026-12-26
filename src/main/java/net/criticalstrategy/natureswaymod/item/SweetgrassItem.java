package net.criticalstrategy.natureswaymod.item;

import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.client.CraftingProgress;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class SweetgrassItem extends Item {

    public static final int USE_DURATION = 40;

    public SweetgrassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Start "using" (holding right-click)
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        // How long they need to hold right-click (in ticks)
        return 40; // 2 seconds
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseTicks) {
        if (entity instanceof Player player && level.isClientSide()) {

            int duration = getUseDuration(stack, entity);
            int progress = duration - remainingUseTicks;

            CraftingProgress.HOLDING_PROGRESS.put(
                    player,
                    new CraftingProgress.HoldProgress(stack, progress, duration)
            );
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {

        if (!level.isClientSide() && entity instanceof Player player) {

            stack.shrink(1);

            ItemStack result = new ItemStack(ModItems.BRAIDED_SWEETGRASS.get());
            if (!player.addItem(result)) {
                player.drop(result, false);
            }

            CraftingProgress.HOLDING_PROGRESS.remove(player);

            // --- LAND-CENTRIC HARMONY ---
            LevelChunk chunk = level.getChunkAt(player.blockPosition());
            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

            if (harmony != null) {
                harmony.recordEvent("handcrafted", level.getGameTime(), false, 24000);
                chunk.markUnsaved();
            }
        }

        return stack;
    }


    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        // Eating animation is visible and obvious for testing
        return ItemUseAnimation.EAT;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player && level.isClientSide()) {
            CraftingProgress.HOLDING_PROGRESS.remove(player);
        }
        return true;
    }
}
