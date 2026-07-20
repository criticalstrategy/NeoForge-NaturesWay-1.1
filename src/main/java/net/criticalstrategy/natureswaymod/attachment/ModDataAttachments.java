package net.criticalstrategy.natureswaymod.attachment;

import net.criticalstrategy.natureswaymod.NaturesWayMod;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModDataAttachments {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, NaturesWayMod.MODID);

    public static final Supplier<AttachmentType<ModHarmonyAttachment>> CHUNK_HARMONY =
            ATTACHMENT_TYPES.register("chunk_harmony", () ->
                    AttachmentType.builder(ModHarmonyAttachment::new)
                            .serialize(ModHarmonyAttachment.CODEC)
                            .sync(ByteBufCodecs.fromCodec(ModHarmonyAttachment.CODEC))
                            .copyOnDeath() // optional
                            .build()
            );

    public static final Supplier<AttachmentType<ModSoilRotationAttachment>> SOIL_ROTATION =
            ATTACHMENT_TYPES.register("soil_rotation", () ->
                    AttachmentType.builder(ModSoilRotationAttachment::new)
                            .serialize(ModSoilRotationAttachment.CODEC)
                            .build()
            );
}