package net.criticalstrategy.natureswaymod.item;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NaturesWayMod.MODID);

    public static final DeferredItem<Item> SWEETGRASS = ITEMS.registerItem("sweetgrass", Item::new, new Item.Properties());
    public static final DeferredItem<Item> BRAIDED_SWEETGRASS = ITEMS.registerItem("braided_sweetgrass", Item::new, new Item.Properties());


    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}