package net.criticalstrategy.natureswaymod.item;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NaturesWayMod.MODID);

    public static final DeferredItem<SweetgrassItem> SWEETGRASS = ITEMS.register("sweetgrass", () -> new SweetgrassItem(new Item.Properties()));
    public static final DeferredItem<Item> BRAIDED_SWEETGRASS = ITEMS.registerItem("braided_sweetgrass", Item::new, new Item.Properties());
    public static final DeferredItem<Item> SWEETGRASS_SEEDS = ITEMS.register("sweetgrass_seeds", () -> new ItemNameBlockItem(ModBlocks.SWEETGRASS_CROP.get(), new Item.Properties()));
    public static final DeferredItem<Item> SOYBEAN = ITEMS.register("soybean", () -> new ItemNameBlockItem(ModBlocks.SOYBEAN_CROP.get(), new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}