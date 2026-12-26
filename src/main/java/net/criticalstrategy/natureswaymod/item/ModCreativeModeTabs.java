package net.criticalstrategy.natureswaymod.item;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NaturesWayMod.MODID);

    public static final Supplier<CreativeModeTab> MAPLE_BLOCK_TAB = CREATIVE_MODE_TAB.register("naturesway_blocks_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(ModBlocks.MAPLE_LOG))
                    .withTabsBefore(Identifier.fromNamespaceAndPath(NaturesWayMod.MODID, "naturesway_items_tab"))
                    .title(Component.translatable("creativetab.natureswaymod.naturesway_blocks"))
                    .displayItems((itemDisplayParameters, output) -> {

                        output.accept(ModBlocks.MAPLE_LOG.get());
                        output.accept(ModBlocks.MAPLE_WOOD.get());
                        output.accept(ModBlocks.STRIPPED_MAPLE_LOG.get());
                        output.accept(ModBlocks.STRIPPED_MAPLE_WOOD.get());

                        output.accept(ModBlocks.MAPLE_PLANKS.get());
                        output.accept(ModBlocks.MAPLE_SAPLING.get());

                        output.accept(ModBlocks.MAPLE_LEAVES.get());
                        output.accept(ModBlocks.HARMONY_LAMP.get());

                        output.accept((ModItems.BRAIDED_SWEETGRASS));
                        output.accept((ModItems.SWEETGRASS));
                        output.accept((ModItems.SWEETGRASS_SEEDS));
                        output.accept((ModItems.SOYBEAN));
                        output.accept(ModItems.NATURE_JOURNAL.get());
                        output.accept(ModItems.MYCORRHIZAL_LENS.get());
                    }).build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TAB.register(eventBus);
    }
}