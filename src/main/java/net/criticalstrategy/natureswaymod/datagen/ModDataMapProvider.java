package net.criticalstrategy.natureswaymod.datagen;

import net.criticalstrategy.natureswaymod.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.FurnaceFuel;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

import java.util.concurrent.CompletableFuture;

public class ModDataMapProvider extends DataMapProvider {
    protected ModDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        this.builder(NeoForgeDataMaps.COMPOSTABLES)
                .add(ModItems.SWEETGRASS_SEEDS.getId(), new Compostable(0.25f), false)
                .add(ModItems.SWEETGRASS.getId(), new Compostable(0.45f), false)
                .add(ModItems.BRAIDED_SWEETGRASS.getId(), new Compostable(0.9f), false);
    }
}
