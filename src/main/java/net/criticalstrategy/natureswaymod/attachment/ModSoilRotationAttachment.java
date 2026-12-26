package net.criticalstrategy.natureswaymod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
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
        private float vitality;
        private String lastOffering;
        private int offeringCount;

        public BlockSoilData(boolean rotated, String lastCropType, float vitality, String lastOffering, int offeringCount) {
            this.rotated = rotated;
            this.lastCropType = lastCropType;
            this.vitality = vitality;
            this.lastOffering = lastOffering;
            this.offeringCount = offeringCount;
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
        
        public float getVitality() {
            return vitality;
        }
        
        public void setVitality(float vitality) {
            this.vitality = Math.max(0, Math.min(100f, vitality));
        }

        public String getLastOffering() {
            return lastOffering;
        }

        public void setLastOffering(String lastOffering) {
            this.lastOffering = lastOffering;
        }

        public int getOfferingCount() {
            return offeringCount;
        }

        public void setOfferingCount(int offeringCount) {
            this.offeringCount = offeringCount;
        }

        public static final Codec<BlockSoilData> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        Codec.BOOL.fieldOf("rotated").forGetter(BlockSoilData::isRotated),
                        Codec.STRING.optionalFieldOf("lastCropType", "").forGetter(BlockSoilData::getLastCropType),
                        Codec.FLOAT.optionalFieldOf("vitality", 100f).forGetter(BlockSoilData::getVitality),
                        Codec.STRING.optionalFieldOf("lastOffering", "").forGetter(BlockSoilData::getLastOffering),
                        Codec.INT.optionalFieldOf("offeringCount", 0).forGetter(BlockSoilData::getOfferingCount)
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
    public static final MapCodec<ModSoilRotationAttachment> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.unboundedMap(
                            Codec.STRING.xmap(
                                    s -> BlockPos.of(Long.parseLong(s)),
                                    pos -> String.valueOf(pos.asLong())
                            ),
                            BlockSoilData.CODEC
                    ).fieldOf("blockDataMap").forGetter(att -> att.blockDataMap)
            ).apply(instance, map -> {
                ModSoilRotationAttachment att = new ModSoilRotationAttachment(null);
                att.blockDataMap.putAll(map);
                return att;
            })
    );
}


