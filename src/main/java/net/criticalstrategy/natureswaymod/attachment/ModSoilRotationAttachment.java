package net.criticalstrategy.natureswaymod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

import java.util.HashMap;
import java.util.Map;

public class ModSoilRotationAttachment {
    private final IAttachmentHolder owner;

    private final Map<BlockPos, BlockSoilData> blockDataMap = new HashMap<>();

    public ModSoilRotationAttachment(IAttachmentHolder owner) {
        this.owner = owner;
    }

    public BlockSoilData getBlockData(BlockPos pos) {
        return blockDataMap.get(pos);
    }

    public void setBlockData(BlockPos pos, BlockSoilData data) {
        blockDataMap.put(pos, data);
    }

    public static class BlockSoilData {
        private boolean rotated;
        private String lastCropType;

        public BlockSoilData(boolean rotated, String lastCropType) {
            this.rotated = rotated;
            this.lastCropType = lastCropType;
        }

        public boolean isRotated() {
            return rotated;
        }

        public void setRotated(boolean rotated) {
            this.rotated = rotated;
        }

        public String getLastCropType() {
            return lastCropType;
        }

        public void setLastCropType(String lastCropType) {
            this.lastCropType = lastCropType;
        }

        public static final Codec<BlockSoilData> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.BOOL.fieldOf("rotated").forGetter(BlockSoilData::isRotated),
                        Codec.STRING.fieldOf("lastCropType").forGetter(BlockSoilData::getLastCropType)
                ).apply(instance, BlockSoilData::new)
        );
    }

    public Map<BlockPos, BlockSoilData> getAllBlockData() {
        return blockDataMap;
    }
    public IAttachmentHolder getOwner() {
        return owner;
    }

    // Codec for the full attachment
    public static final Codec<ModSoilRotationAttachment> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.unboundedMap(
                            BlockPos.CODEC,
                            BlockSoilData.CODEC
                    ).fieldOf("blockDataMap").forGetter(att -> att.blockDataMap)
            ).apply(instance, map -> {
                ModSoilRotationAttachment att = new ModSoilRotationAttachment(null);
                att.blockDataMap.putAll(map);
                return att;
            })
    );
}


