package net.criticalstrategy.natureswaymod.world;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModChunkGetter {

    private static final Set<LevelChunk> ACTIVE_CHUNKS = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel().isClientSide()) return;

        if (event.getChunk() instanceof LevelChunk chunk) {
            ACTIVE_CHUNKS.add(chunk);
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getChunk() instanceof LevelChunk chunk) {
            ACTIVE_CHUNKS.remove(chunk);
        }
    }

    public static Set<LevelChunk> getActiveChunks() {
        return ACTIVE_CHUNKS;
    }
}
