package net.criticalstrategy.natureswaymod.event;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.attachment.ModSoilRotationAttachment;
import net.criticalstrategy.natureswaymod.datagen.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

import java.util.Set;

@EventBusSubscriber(modid = NaturesWayMod.MODID)
public class ModBlockEvents {

    @SubscribeEvent
    public static void onCropPlant(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player)) return;

        Level level = (Level) event.getLevel();
        BlockPos soilPos = event.getPos().below(); // tilled soil
        BlockState placed = event.getPlacedBlock();
        Block block = placed.getBlock();

        // Get the soil rotation attachment
        ModSoilRotationAttachment soil = level.getData(ModDataAttachments.SOIL_ROTATION.get());
        if (soil == null) return;

        // Get or create BlockSoilData for this soil
        ModSoilRotationAttachment.BlockSoilData data = soil.getBlockData(soilPos);
        if (data == null) data = new ModSoilRotationAttachment.BlockSoilData(true, null);

        // Convert stored last crop string to ResourceKey<Block>
        ResourceKey<Block> lastCropKey = data.getLastCropType() != null
                ? ResourceKey.create(Registries.BLOCK, ResourceLocation.tryParse(data.getLastCropType()))
                : null;

        ResourceKey<Block> newCropKey = ResourceKey.create(Registries.BLOCK, BuiltInRegistries.BLOCK.getKey(block));

        boolean rotated = true; // first planting defaults to rotated

        if (lastCropKey != null) {
            // Check tags for last crop
            boolean lastDepleter = BuiltInRegistries.BLOCK.getHolderOrThrow(lastCropKey)
                    .is(ModTags.Blocks.NITROGEN_DEPLETERS);
            boolean lastFixer = BuiltInRegistries.BLOCK.getHolderOrThrow(lastCropKey)
                    .is(ModTags.Blocks.NITROGEN_FIXERS);

            // Check tags for new crop
            boolean newDepleter = BuiltInRegistries.BLOCK.getHolderOrThrow(newCropKey)
                    .is(ModTags.Blocks.NITROGEN_DEPLETERS);
            boolean newFixer = BuiltInRegistries.BLOCK.getHolderOrThrow(newCropKey)
                    .is(ModTags.Blocks.NITROGEN_FIXERS);

            // rotated only if category differs
            rotated = (lastDepleter && !newDepleter) || (lastFixer && !newFixer)
                    || (!lastDepleter && !lastFixer && (newDepleter || newFixer));
        }

        // Save updated info
        data.setRotated(rotated);
        data.setLastCropType(BuiltInRegistries.BLOCK.getKey(block).toString()); // store registry name
        soil.setBlockData(soilPos, data);
    }

    @SubscribeEvent
    public static void onCropGrow(CropGrowEvent.Pre event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;

        BlockPos cropPos = event.getPos();
        BlockPos soilPos = cropPos.below();

        // Return if soil isn't tracked
        ModSoilRotationAttachment soilAttachment =
                level.getData(ModDataAttachments.SOIL_ROTATION.get());
        if (soilAttachment == null) return;

        ModSoilRotationAttachment.BlockSoilData data =
                soilAttachment.getBlockData(soilPos);
        if (data == null) return;

        // If rotated → boost growth
        if (data.isRotated()) {
            // Override vanilla and force growth this tick
            event.setResult(CropGrowEvent.Pre.Result.GROW);
        }
    }
}