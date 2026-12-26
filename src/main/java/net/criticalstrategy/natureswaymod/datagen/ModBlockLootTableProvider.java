package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.criticalstrategy.natureswaymod.block.custom.SweetgrassCropBlock;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Set;

public class ModBlockLootTableProvider extends BlockLootSubProvider {
    protected ModBlockLootTableProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {

        this.dropSelf(ModBlocks.MAPLE_LOG.get());
        this.dropSelf(ModBlocks.MAPLE_WOOD.get());
        this.dropSelf(ModBlocks.STRIPPED_MAPLE_LOG.get());
        this.dropSelf(ModBlocks.STRIPPED_MAPLE_WOOD.get());
        this.dropSelf(ModBlocks.MAPLE_PLANKS.get());
        this.dropSelf(ModBlocks.MAPLE_SAPLING.get());
        this.dropSelf(ModBlocks.HARMONY_LAMP.get());

        this.add(ModBlocks.MAPLE_LEAVES.get(), block ->
                createLeavesDrops(block, ModBlocks.MAPLE_SAPLING.get(), NORMAL_LEAVES_SAPLING_CHANCES));

        LootItemCondition.Builder lootItemConditionBuilder = LootItemBlockStatePropertyCondition.hasBlockStateProperties(ModBlocks.SWEETGRASS_CROP.get())
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(SweetgrassCropBlock.AGE, 3));

        this.add(ModBlocks.SWEETGRASS_CROP.get(), this.createCropDrops(ModBlocks.SWEETGRASS_CROP.get(),
                ModItems.SWEETGRASS.get(), ModItems.SWEETGRASS_SEEDS.get(), lootItemConditionBuilder));

        this.add(ModBlocks.SOYBEAN_CROP.get(), this.createCropDrops(ModBlocks.SOYBEAN_CROP.get(),
                ModItems.SOYBEAN.get(), ModItems.SOYBEAN.get(), lootItemConditionBuilder));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(Holder::value)::iterator;
    }
}