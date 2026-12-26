package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.criticalstrategy.natureswaymod.block.custom.HarmonyLampBlock;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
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
        
        createHarmonyLamp(blockModels);

        // --- Items ---
        itemModels.generateFlatItem(ModItems.SWEETGRASS.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.BRAIDED_SWEETGRASS.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.NATURE_JOURNAL.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ModItems.MYCORRHIZAL_LENS.get(), ModelTemplates.FLAT_ITEM);
    }

    // The lamp has one texture per mood, so each harmony state picks a model. The item shows the neutral one.
    private static void createHarmonyLamp(BlockModelGenerators blockModels) {
        Block lamp = ModBlocks.HARMONY_LAMP.get();
        Identifier negative = createLampModel(blockModels, lamp, "_negative");
        Identifier neutral = createLampModel(blockModels, lamp, "_neutral");
        Identifier positive = createLampModel(blockModels, lamp, "_positive");

        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(lamp)
                .with(PropertyDispatch.initial(HarmonyLampBlock.HARMONY_STATE).generate(state ->
                        BlockModelGenerators.plainVariant(state < 2 ? negative : state == 2 ? neutral : positive))));
        blockModels.registerSimpleItemModel(lamp, neutral);
    }

    private static Identifier createLampModel(BlockModelGenerators blockModels, Block lamp, String suffix) {
        return ModelTemplates.CUBE_ALL.createWithSuffix(lamp, suffix,
                TextureMapping.cube(TextureMapping.getBlockTexture(lamp, suffix)), blockModels.modelOutput);
    }
}
