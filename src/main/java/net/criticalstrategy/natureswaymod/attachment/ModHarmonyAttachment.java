package net.criticalstrategy.natureswaymod.harmony;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.IAttachmentHolder;

public class HarmonyManager {
    private final IAttachmentHolder owner; // store the attached entity/player
    private int harmony;

    // Constructor NeoForge expects
    public HarmonyManager(IAttachmentHolder owner) {
        this.owner = owner;
        this.harmony = 0; // default value
    }

    // Optional: codec constructor for serialize/sync
    public HarmonyManager(int harmony) {
        this.owner = null; // only for codec
        this.harmony = harmony;
    }

    public int getHarmony() {
        return harmony;
    }

    public void setHarmony(int value) {
        this.harmony = value;
    }

    public void addHarmony(int amount) {
        this.harmony += amount;
    }

    public void modifyHarmony(Player player, int delta) {
        this.harmony += delta;
        player.setData(ModDataAttachments.PLAYER_HARMONY.get(), this);
    }

    public IAttachmentHolder getOwner() {
        return owner;
    }

    // Required for serialize() and sync
    public static final Codec<HarmonyManager> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.INT.fieldOf("harmony").forGetter(HarmonyManager::getHarmony)
            ).apply(instance, HarmonyManager::new) // uses int constructor for codec
    );
}
