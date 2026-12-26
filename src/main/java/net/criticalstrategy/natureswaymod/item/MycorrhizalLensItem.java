package net.criticalstrategy.natureswaymod.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public class MycorrhizalLensItem extends Item {
    public MycorrhizalLensItem(Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        Level level = context.getLevel();
        net.minecraft.core.BlockPos pos = context.getClickedPos();
        net.minecraft.world.level.block.state.BlockState state = level.getBlockState(pos);
        
        net.minecraft.core.BlockPos soilPos = pos;
        boolean isSoilOrCrop = false;
        
        if (state.getBlock() instanceof net.minecraft.world.level.block.CropBlock || state.is(net.minecraft.tags.BlockTags.CROPS)) {
            soilPos = pos.below();
            isSoilOrCrop = true;
        } else if (state.is(net.minecraft.tags.BlockTags.DIRT) || state.is(net.minecraft.world.level.block.Blocks.FARMLAND)) {
            isSoilOrCrop = true;
        }
        
        if (isSoilOrCrop) {
            if (!level.isClientSide()) {
                LevelChunk chunk = level.getChunkAt(soilPos);
                net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment soil = chunk.getData(net.criticalstrategy.natureswaymod.attachment.ModDataAttachments.SOIL_ROTATION.get());
                
                Player player = context.getPlayer();
                if (soil != null && soil.getBlockData(soilPos) != null) {
                    net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment.BlockSoilData data = soil.getBlockData(soilPos);
                    if (player != null) {
                        player.sendSystemMessage(Component.literal("§2§l=== MYCORRHIZAL SOIL DIAGNOSTIC ==="));
                        
                        String vitColor = data.getVitality() > 80f ? "§a" : (data.getVitality() < 30f ? "§c" : "§e");
                        player.sendSystemMessage(Component.literal(String.format("§eSoil Vitality: %s%.1f / 100.0", vitColor, data.getVitality())));
                        
                        String cropType = data.getLastCropType() != null && !data.getLastCropType().isEmpty() ? data.getLastCropType() : "None";
                        player.sendSystemMessage(Component.literal("§eLast Root System: §f" + cropType));
                        player.sendSystemMessage(Component.literal("§eCrop Rotation Respected: " + (data.isRotated() ? "§aYes (+1 Vitality on Maturity)" : "§cNo / Monoculture Exhaustion (-3 Vitality)")));
                        
                        if (data.getLastOffering() != null && !data.getLastOffering().isEmpty()) {
                            float returns = Math.max(0f, 100f - (data.getOfferingCount() * 25f));
                            player.sendSystemMessage(Component.literal(String.format("§eLast Gift of Gratitude: §f%s §7(Count: %d, Return Efficiency: %.0f%%)", 
                                    data.getLastOffering(), data.getOfferingCount(), returns)));
                        } else {
                            player.sendSystemMessage(Component.literal("§7No offerings placed on this soil. Return organic gifts (Sweetgrass, Seeds) to replenish vitality."));
                        }
                    }
                } else if (player != null) {
                    player.sendSystemMessage(Component.literal("§7Virgin soil. No crop or disturbance history tracked."));
                }
            }
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        
        return net.minecraft.world.InteractionResult.PASS;
    }
}
