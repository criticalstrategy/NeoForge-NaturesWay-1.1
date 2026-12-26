package net.criticalstrategy.natureswaymod.block.entity;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NaturesWayMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<net.criticalstrategy.natureswaymod.block.entity.HarmonyLampBlockEntity>> HARMONY_LAMP_BE =
            BLOCK_ENTITIES.register("harmony_lamp_be", () ->
                    new net.minecraft.world.level.block.entity.BlockEntityType<>(net.criticalstrategy.natureswaymod.block.entity.HarmonyLampBlockEntity::new, ModBlocks.HARMONY_LAMP.get()));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
