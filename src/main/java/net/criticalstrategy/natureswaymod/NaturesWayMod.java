package net.criticalstrategy.natureswaymod;

import net.criticalstrategy.natureswaymod.block.ModBlocks;
import net.criticalstrategy.natureswaymod.attachment.ModDataAttachments;
import net.criticalstrategy.natureswaymod.event.PlayerEvents;
import net.criticalstrategy.natureswaymod.item.ModCreativeModeTabs;
import net.criticalstrategy.natureswaymod.item.ModItems;
import net.criticalstrategy.natureswaymod.network.ModNetworking;
import net.criticalstrategy.natureswaymod.network.ModSyncPayload;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(NaturesWayMod.MODID)
public class NaturesWayMod {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "natureswaymod";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public NaturesWayMod(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (ExampleMod) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        ModCreativeModeTabs.register(modEventBus);

        modEventBus.register(ModNetworking.class);

        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModDataAttachments.ATTACHMENTS.register(modEventBus);
        NeoForge.EVENT_BUS.register(PlayerEvents.class);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

    }

    private void commonSetup(FMLCommonSetupEvent event) {

    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {

    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {

    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @EventBusSubscriber(modid = NaturesWayMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static class ClientModEvents {
        @SubscribeEvent
        static void onClientSetup(FMLClientSetupEvent event) {

        }
    }
    public static void setHarmony(ServerPlayer player, int value) {
        player.setData(ModDataAttachments.PLAYER_HARMONY, value);
        ModSyncPayload.sync(player, value);
    }

}
