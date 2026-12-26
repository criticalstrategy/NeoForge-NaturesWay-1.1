package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class ModModelProvider extends ModelProvider {
    public ModModelProvider(PackOutput packOutput) {
        super(packOutput, NaturesWayMod.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        // --- Blocks ---
        // Log & Wood blocks
        blockModels.woodProvider(ModBlocks.MAPLE_LOG.get())
                .log(ModBlocks.MAPLE_LOG.get())
                .wood(ModBlocks.MAPLE_WOOD.get());
        blockModels.woodProvider(ModBlocks.STRIPPED_MAPLE_LOG.get())
                .log(ModBlocks.STRIPPED_MAPLE_LOG.get())
                .wood(ModBlocks.STRIPPED_MAPLE_WOOD.get());

        // Planks
        blockModels.createTrivialCube(ModBlocks.MAPLE_PLANKS.get());

        // Leaves
        blockModels.createTrivialBlock(ModBlocks.MAPLE_LEAVES.get(), TexturedModel.LEAVES);

        // Sapling (registers cross block state and item model)
        blockModels.createCrossBlockWithDefaultItem(ModBlocks.MAPLE_SAPLING.get(), BlockModelGenerators.PlantType.NOT_TINTED);

        // Crops
        blockModels.createCropBlock(ModBlocks.SWEETGRASS_CROP.get(), BlockStateProperties.AGE_7, 0, 1, 2, 3, 4, 5, 6, 7);
        blockModels.createCropBlock(ModBlocks.SOYBEAN_CROP.get(), BlockStateProperties.AGE_3, 0, 1, 2, 3);
        
        blockModels.createTrivialCube(ModBlocks.HARMONY_LAMP.get());
        
        // --- Items ---
        itemModels.generateFlatItem(ModItems.SWEETGRASS.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.BRAIDED_SWEETGRASS.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.NATURE_JOURNAL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.MYCORRHIZAL_LENS.get(), ModelTemplates.FLAT_ITEM);
    }
}
