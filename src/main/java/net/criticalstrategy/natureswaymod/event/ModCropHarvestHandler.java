package net.criticalstrategy.natureswaymod.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;

import java.util.*;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModCropHarvestHandler {

    private static final Map<UUID, HarvestSession> ACTIVE_FIELDS = new HashMap<>();
    private static final long SESSION_DURATION_MS = 30000; // 8 seconds

    private record HarvestSession(Set<BlockPos> field, int total, int broken, long expires, boolean penalized) {}

    @SubscribeEvent
    public static void onCropBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        LevelAccessor accessor = event.getLevel();

        // Ensure we only run on real worlds, not fake ones
        if (!(accessor instanceof Level level)) return;
        if (player == null || level.isClientSide()) return;

        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof CropBlock crop)) return;

        UUID id = player.getUUID();
        HarvestSession session = ACTIVE_FIELDS.get(id);
        long now = System.currentTimeMillis();

        // Check if session is expired or not started
        if (session == null || now > session.expires) {
            Set<BlockPos> field = floodFillField((ServerLevel) level, pos, state);
            int total = field.size();

            session = new HarvestSession(field, total, 0, now + SESSION_DURATION_MS, false);
            ACTIVE_FIELDS.put(id, session);
        }

        // Remove the block if it is part of the field
        if (session.field().remove(pos)) {
            int broken = session.broken() + 1;

            HarvestSession updated = new HarvestSession(
                    session.field(),
                    session.total(),
                    broken,
                    session.expires(),
                    session.penalized()
            );
            ACTIVE_FIELDS.put(id, updated);

            double ratio = (double) broken / (double) session.total();

            if (ratio >= 0.5) {
                if (!session.penalized()) {

                    // Identify the chunk where the overharvest occurred
                    LevelChunk chunk = level.getChunkAt(pos);
                    var harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

                    // Mark the land as harmed
                    harmony.recordOverharvest(level.getGameTime());
                    chunk.setUnsaved(true);

                    // Mark the session as penalized so it only happens once
                    HarvestSession updatedSession = new HarvestSession(
                            session.field(),
                            session.total(),
                            broken,
                            session.expires(),
                            true
                    );
                    ACTIVE_FIELDS.put(id, updatedSession);
                }
            }
        }
    }

    private static Set<BlockPos> floodFillField(ServerLevel level, BlockPos start, BlockState targetState) {
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();

        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();

            for (BlockPos offset : new BlockPos[]{
                    current.north(), current.south(), current.east(), current.west()
            }) {
                if (!visited.contains(offset)) {
                    BlockState state = level.getBlockState(offset);

                    if (state.is(targetState.getBlock())) {
                        visited.add(offset);
                        queue.add(offset);

                        if (visited.size() > 512)
                            return visited; // Failsafe for giant fields
                    }
                }
            }
        }

        return visited;
    }
}
