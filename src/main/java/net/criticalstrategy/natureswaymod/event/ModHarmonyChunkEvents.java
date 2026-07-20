package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModHarmonyChunkEvents {

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof Level level)) return;
        if (level.isClientSide()) return;

        ChunkAccess chunk = event.getChunk();
        ModHarmonyAttachment harmony =
                chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

        if (event.isNewChunk()) {
            harmony.currentState = ModHarmonyAttachment.State.RESTING;
            harmony.progress = 0f;
            harmony.damageCount = 0;
        }
    }
}
