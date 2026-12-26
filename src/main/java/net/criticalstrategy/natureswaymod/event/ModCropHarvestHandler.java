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
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;

import java.util.*;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModCropHarvestHandler {

    private static final Map<UUID, HarvestSession> ACTIVE_FIELDS = new HashMap<>();
    private static final long SESSION_DURATION_MS = 30000; // 8 seconds

    private record HarvestSession(Set<BlockPos> field, int total, int broken, long expires, boolean penalized) {}

    @SubscribeEvent
    public static void onCropBreak(BreakBlockEvent event) {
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
            boolean hasPermission = ModBlockEvents.PermissionTracker.hasPermission(player, pos, level.getGameTime());

            HarvestSession updated = new HarvestSession(
                    session.field(),
                    session.total(),
                    broken,
                    session.expires(),
                    session.penalized()
            );
            ACTIVE_FIELDS.put(id, updated);

            LevelChunk chunk = level.getChunkAt(pos);
            var harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());

            // Principle 1: Never take the first / lone plant without permission
            if (session.total() == 1 && !hasPermission && harmony != null) {
                harmony.recordEvent("lastOfItsKind", level.getGameTime(), true, 24000);
                chunk.markUnsaved();
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou took the solitary plant without asking. The stand has vanished."));
            }

            // Principle 2: Never take the last remaining plant (leaving nothing to reseed)
            if (session.field().isEmpty() && session.total() > 1 && !hasPermission && harmony != null) {
                harmony.recordEvent("lastOfItsKind", level.getGameTime(), true, 24000);
                chunk.markUnsaved();
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§cYou took the very last plant. Nothing remains to reseed the stand."));
            }

            double ratio = (double) broken / (double) session.total();

            // Principle 3: Take only what you need (never more than half)
            if (ratio > 0.5) {
                if (!session.penalized() && harmony != null) {
                    // Mark the land as harmed
                    harmony.recordEvent("overharvested", level.getGameTime(), true, 24000);
                    chunk.markUnsaved();
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§eYou took more than half the stand. The land remembers greed."));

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
