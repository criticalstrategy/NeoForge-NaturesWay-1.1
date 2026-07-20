package net.criticalstrategy.natureswaymod.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

public class ModSoilFertilityAttachment {
    private final IAttachmentHolder owner; // store the attached entity/player
    private float nitrogen;

    public ModSoilFertilityAttachment(IAttachmentHolder owner) {
        this.owner = owner;
        this.nitrogen = 0; // default value
    }

    // Optional: codec constructor for serialize/sync
    public ModSoilFertilityAttachment(float nitrogen) {
        this.owner = null; // only for codec
        this.nitrogen = nitrogen;
    }

    public float getNitrogen() {
        return nitrogen;
    }

    public void setNitrogen(float nitrogen) {
        this.nitrogen = nitrogen;
    }

    public void modifyNitrogen(Player player, float delta) {
        this.nitrogen += delta;
        player.setData(ModDataAttachments.SOIL_FERTILITY.get(), this);
    }

    public IAttachmentHolder getOwner() {
        return owner;
    }

    public static final Codec<ModSoilFertilityAttachment> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.unboundedMap(BlockPos.CODEC, Codec.INT)
                            .fieldOf("fertility")
                            .forGetter(a -> a.fertilityMap)
            ).apply(instance, map -> {
                ModSoilFertilityAttachment att = new ModSoilFertilityAttachment();
                att.fertilityMap.putAll(map);
                return att;
            }));
}
