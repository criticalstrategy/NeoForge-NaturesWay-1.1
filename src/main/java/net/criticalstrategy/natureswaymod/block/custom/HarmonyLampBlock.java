package net.criticalstrategy.natureswaymod.block.custom;

import net.criticalstrategy.natureswaymod.block.entity.HarmonyLampBlockEntity;
import net.criticalstrategy.natureswaymod.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

public class HarmonyLampBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<HarmonyLampBlock> CODEC = simpleCodec(HarmonyLampBlock::new);
    // 0 = Dead, 1 = Disturbed, 2 = Resting, 3 = Flourishing, 4 = Sacred
    public static final IntegerProperty HARMONY_STATE = IntegerProperty.create("harmony_state", 0, 4);

    public HarmonyLampBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HARMONY_STATE, 2));
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HARMONY_STATE);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HarmonyLampBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.HARMONY_LAMP_BE.get(),
                level.isClientSide() ? HarmonyLampBlockEntity::clientTick : HarmonyLampBlockEntity::serverTick);
    }
}
