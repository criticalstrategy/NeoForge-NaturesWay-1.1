package net.criticalstrategy.natureswaymod.block;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.block.custom.ModFlammableRotatedPillarBlock;
import net.criticalstrategy.natureswaymod.block.custom.SoybeanCropBlock;
import net.criticalstrategy.natureswaymod.block.custom.SweetgrassCropBlock;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.criticalstrategy.natureswaymod.worldgen.tree.ModTreeGrowers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

import java.util.function.Function;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(NaturesWayMod.MODID);

    public static final DeferredBlock<Block> MAPLE_LOG = registerBlock("maple_log",
            ModFlammableRotatedPillarBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final DeferredBlock<Block> MAPLE_WOOD = registerBlock("maple_wood",
            ModFlammableRotatedPillarBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD));
    public static final DeferredBlock<Block> STRIPPED_MAPLE_LOG = registerBlock("stripped_maple_log",
            ModFlammableRotatedPillarBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG));
    public static final DeferredBlock<Block> STRIPPED_MAPLE_WOOD = registerBlock("stripped_maple_wood",
            ModFlammableRotatedPillarBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD));
            
    public static final DeferredBlock<Block> SWEETGRASS_CROP = BLOCKS.registerBlock("sweetgrass_crop",
            SweetgrassCropBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT));
    public static final DeferredBlock<Block> SOYBEAN_CROP = BLOCKS.registerBlock("soybean_crop",
            SoybeanCropBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BEETROOTS));

    public static final DeferredBlock<Block> HARMONY_LAMP = registerBlock("harmony_lamp",
            p -> new net.criticalstrategy.natureswaymod.block.custom.HarmonyLampBlock(p), 
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).lightLevel(state -> {
                int harmonyState = state.getValue(net.criticalstrategy.natureswaymod.block.custom.HarmonyLampBlock.HARMONY_STATE);
                return switch (harmonyState) {
                    case 4 -> 15;
                    case 3 -> 11;
                    case 2 -> 7;
                    case 1 -> 3;
                    default -> 0;
                };
            }));

    public static final DeferredBlock<Block> MAPLE_PLANKS = registerBlock("maple_planks",
            p -> new Block(p) {
                @Override
                public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return true;
                }

                @Override
                public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 20;
                }

                @Override
                public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 5;
                }
            }, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));

    public static final DeferredBlock<Block> MAPLE_LEAVES = registerBlock("maple_leaves",
            p -> new UntintedParticleLeavesBlock(0.05F, net.minecraft.core.particles.ParticleTypes.CHERRY_LEAVES, p) {
                @Override
                public com.mojang.serialization.MapCodec<UntintedParticleLeavesBlock> codec() {
                    return UntintedParticleLeavesBlock.CODEC;
                }

                @Override
                public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return true;
                }

                @Override
                public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 60;
                }

                @Override
                public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
                    return 30;
                }
            }, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));

    public static final DeferredBlock<Block> MAPLE_SAPLING = registerBlock("maple_sapling",
            p -> new SaplingBlock(ModTreeGrowers.MAPLE, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, T> block, Supplier<BlockBehaviour.Properties> properties) {
        DeferredBlock<T> toReturn = BLOCKS.registerBlock(name, block, properties);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        ModItems.ITEMS.registerSimpleBlockItem(name, block);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
