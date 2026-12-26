package net.criticalstrategy.natureswaymod.client;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

public class CraftingProgress {

    // Map player → progress info
    public static final Map<Player, HoldProgress> HOLDING_PROGRESS = new HashMap<>();

    public static class HoldProgress {
        public final ItemStack stack;
        public final int progress;
        public final int duration;
        public final String label;

        public HoldProgress(ItemStack stack, int progress, int duration) {
            this(stack, progress, duration, "Braiding Sweetgrass...");
        }

        public HoldProgress(ItemStack stack, int progress, int duration, String label) {
            this.stack = stack;
            this.progress = progress;
            this.duration = duration;
            this.label = label;
        }
    }
}