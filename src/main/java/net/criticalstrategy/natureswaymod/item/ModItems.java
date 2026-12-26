package net.criticalstrategy.natureswaymod.item;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NaturesWayMod.MODID);

    public static final DeferredItem<SweetgrassItem> SWEETGRASS = ITEMS.registerItem("sweetgrass", SweetgrassItem::new);
    public static final DeferredItem<Item> BRAIDED_SWEETGRASS = ITEMS.registerItem("braided_sweetgrass", Item::new);
    public static final DeferredItem<BlockItem> SWEETGRASS_SEEDS = ITEMS.registerItem("sweetgrass_seeds",
            p -> new net.minecraft.world.item.BlockItem(ModBlocks.SWEETGRASS_CROP.get(), p.useItemDescriptionPrefix()));
    public static final DeferredItem<BlockItem> SOYBEAN = ITEMS.registerItem("soybean",
            p -> new net.minecraft.world.item.BlockItem(ModBlocks.SOYBEAN_CROP.get(), p.useItemDescriptionPrefix()));
    public static final DeferredItem<NatureJournalItem> NATURE_JOURNAL = ITEMS.registerItem("nature_journal", NatureJournalItem::new);
    public static final DeferredItem<MycorrhizalLensItem> MYCORRHIZAL_LENS = ITEMS.registerItem("mycorrhizal_lens", 
            p -> new MycorrhizalLensItem(p.stacksTo(1)));


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}