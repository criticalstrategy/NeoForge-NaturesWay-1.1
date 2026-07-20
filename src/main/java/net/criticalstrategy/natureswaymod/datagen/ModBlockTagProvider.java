package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;
import java.util.concurrent.CompletableFuture;

public class ModBlockTagProvider extends BlockTagsProvider {
    public ModBlockTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, NaturesWayMod.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {

        this.tag(BlockTags.LOGS_THAT_BURN)
                .add(ModBlocks.MAPLE_LOG.get())
                .add(ModBlocks.MAPLE_WOOD.get())
                .add(ModBlocks.STRIPPED_MAPLE_LOG.get())
                .add(ModBlocks.STRIPPED_MAPLE_WOOD.get());

        // 🌿 Add nitrogen-fixing crops
        tag(ModTags.Blocks.NITROGEN_FIXERS)
                .add(ModBlocks.SOYBEAN_CROP.get());

        // 🌾 Add nitrogen-depleting crops
        tag(ModTags.Blocks.NITROGEN_DEPLETERS)
                .add(net.minecraft.world.level.block.Blocks.WHEAT)
                .add(net.minecraft.world.level.block.Blocks.CARROTS)
                .add(ModBlocks.SWEETGRASS_CROP.get())
                .add(net.minecraft.world.level.block.Blocks.POTATOES);
    }
}