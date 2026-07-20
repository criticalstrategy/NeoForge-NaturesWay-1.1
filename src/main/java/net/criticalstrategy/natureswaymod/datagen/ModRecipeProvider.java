package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.BRAIDED_SWEETGRASS.get())
                .pattern("S")
                .pattern("S")
                .pattern("S")
                .define('S', ModItems.SWEETGRASS.get())
                .unlockedBy("has_sweetgrass", has(ModItems.SWEETGRASS)).save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.MAPLE_WOOD.get())
                .pattern("LL")
                .pattern("LL")
                .define('L', ModBlocks.MAPLE_LOG.get())
                .unlockedBy("has_maple_log", has(ModBlocks.MAPLE_LOG)).save(recipeOutput);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModBlocks.MAPLE_PLANKS.get(), 4)
                .requires(ModBlocks.MAPLE_LOG)
                .unlockedBy("has_maple_block", has(ModBlocks.MAPLE_LOG)).save(recipeOutput);
    }
}