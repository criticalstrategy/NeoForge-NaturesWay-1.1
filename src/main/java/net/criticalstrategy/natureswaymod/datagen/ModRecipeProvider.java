package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

public class ModRecipeProvider extends RecipeProvider.Runner {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, RecipeOutput output) {
        return new RecipeProvider(registries, output) {
            @Override
            protected void buildRecipes() {
                var itemGetter = registries.lookupOrThrow(Registries.ITEM);

                ShapedRecipeBuilder.shaped(itemGetter, RecipeCategory.MISC, ModItems.BRAIDED_SWEETGRASS.get())
                        .pattern("S")
                        .pattern("S")
                        .pattern("S")
                        .define('S', ModItems.SWEETGRASS.get())
                        .unlockedBy("has_sweetgrass", has(ModItems.SWEETGRASS.get())).save(output);

                ShapedRecipeBuilder.shaped(itemGetter, RecipeCategory.MISC, ModBlocks.MAPLE_WOOD.get())
                        .pattern("LL")
                        .pattern("LL")
                        .define('L', ModBlocks.MAPLE_LOG.get())
                        .unlockedBy("has_maple_log", has(ModBlocks.MAPLE_LOG.get())).save(output);

                ShapelessRecipeBuilder.shapeless(itemGetter, RecipeCategory.MISC, ModBlocks.MAPLE_PLANKS.get(), 4)
                        .requires(ModBlocks.MAPLE_LOG.get())
                        .unlockedBy("has_maple_block", has(ModBlocks.MAPLE_LOG.get())).save(output);

                ShapedRecipeBuilder.shaped(itemGetter, RecipeCategory.MISC, ModItems.NATURE_JOURNAL.get())
                        .pattern("FFF")
                        .pattern("FBF")
                        .pattern("FFF")
                        .define('F', net.minecraft.tags.ItemTags.SMALL_FLOWERS)
                        .define('B', net.minecraft.world.item.Items.BOOK)
                        .unlockedBy("has_book", has(net.minecraft.world.item.Items.BOOK)).save(output);

                ShapedRecipeBuilder.shaped(itemGetter, RecipeCategory.MISC, ModItems.MYCORRHIZAL_LENS.get())
                        .pattern("BSR")
                        .pattern("SGS")
                        .pattern("CSW")
                        .define('G', net.minecraft.world.item.Items.GLASS_PANE)
                        .define('S', ModItems.BRAIDED_SWEETGRASS.get())
                        .define('R', net.minecraft.world.item.Items.RED_MUSHROOM)
                        .define('B', net.minecraft.world.item.Items.BROWN_MUSHROOM)
                        .define('C', net.minecraft.world.item.Items.CRIMSON_FUNGUS)
                        .define('W', net.minecraft.world.item.Items.WARPED_FUNGUS)
                        .unlockedBy("has_braided_sweetgrass", has(ModItems.BRAIDED_SWEETGRASS.get())).save(output);
            }
        };
    }

    @Override
    public String getName() {
        return "Nature's Way Recipes";
    }
}