package net.criticalstrategy.natureswaymod.block.entity;

import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModHarmonyAttachment;
import net.criticalstrategy.natureswaymod.block.custom.HarmonyLampBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public class HarmonyLampBlockEntity extends BlockEntity {
    private int tickCount = 0;

    public HarmonyLampBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HARMONY_LAMP_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HarmonyLampBlockEntity entity) {
        entity.tickCount++;

        if (entity.tickCount >= 200) {
            entity.tickCount = 0;

            LevelChunk chunk = level.getChunkAt(pos);
            ModHarmonyAttachment harmony = chunk.getData(ModDataAttachments.CHUNK_HARMONY.get());
            if (harmony != null) {
                int newStateValue = switch (harmony.currentState) {
                    case SACRED -> 4;
                    case FLOURISHING -> 3;
                    case RESTING -> 2;
                    case DISTURBED -> 1;
                    case DEAD -> 0;
                };

                int currentStateValue = state.getValue(HarmonyLampBlock.HARMONY_STATE);
                if (newStateValue != currentStateValue) {
                    level.setBlock(pos, state.setValue(HarmonyLampBlock.HARMONY_STATE, newStateValue), 3);
                }
            }
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, HarmonyLampBlockEntity entity) {
        int harmonyState = state.getValue(HarmonyLampBlock.HARMONY_STATE);

        // Spawn red smoke particles for DEAD (0)
        if (harmonyState == 0) {
            if (level.getRandom().nextFloat() < 0.1f) {
                double x = pos.getX() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.5;
                double y = pos.getY() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.5;
                double z = pos.getZ() + 0.5 + (level.getRandom().nextDouble() - 0.5) * 0.5;
                level.addParticle(ParticleTypes.DAMAGE_INDICATOR, x, y, z, 0, 0.05, 0);
            }
        }
    }
}
