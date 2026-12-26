package net.criticalstrategy.natureswaymod.datagen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class ModTags {

    public static class Blocks {
        public static final TagKey<Block> NITROGEN_FIXERS = create("nitrogen_fixers");
        public static final TagKey<Block> NITROGEN_DEPLETERS = create("nitrogen_depleters");

        private static TagKey<Block> create(String name) {
            return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("natureswaymod", name));
        }
    }
}
