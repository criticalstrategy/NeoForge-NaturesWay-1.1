package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModBlockEvents {

    @SubscribeEvent
    public static void attachSoilFertility(AttachDataEvent.Block event) {
        BlockState state = event.getState();

        if (state.is(Blocks.FARMLAND)) {
            event.attach(ModDataAttachments.SOIL_FERTILITY.get());
        }
    }
}
