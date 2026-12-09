package com.cham.backcraft;

import com.cham.backcraft.block.ModBlocks;
import com.cham.backcraft.blockEntity.ModBlockEntity;
import com.cham.backcraft.effect.ModEffectEvents;
import com.cham.backcraft.effect.ModMobEffects;
import com.cham.backcraft.enchantment.ModEnchantmentEventHandler;
import com.cham.backcraft.entity.ModEntityRegister;
import com.cham.backcraft.entity.smiler.SmilerRenderEventHandler;
import com.cham.backcraft.entity.window.WindowRenderEventHandler;
import com.cham.backcraft.event.CommonEvents;
import com.cham.backcraft.item.ModCreativeModTabs;
import com.cham.backcraft.item.ModItems;
import com.cham.backcraft.item.ModPotions;
import com.cham.backcraft.worldgen.ModChunkGenerators;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(Backcraft.MODID)
public class Backcraft {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "backcraft";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    public Backcraft(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        ModBlockEntity.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModEntityRegister.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeModTabs.register(modEventBus);
        ModPotions.register(modEventBus);
        ModChunkGenerators.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (Backcraft) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(ModEffectEvents.class);
        NeoForge.EVENT_BUS.register(ModEnchantmentEventHandler.class);
        NeoForge.EVENT_BUS.register(CommonEvents.class);

        modEventBus.register(SmilerRenderEventHandler.class);
        modEventBus.register(WindowRenderEventHandler.class);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {

        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ModBlocks.FIRE_SALT_ORE.get());
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            //event.accept(ModItems.ALMOND_WATER.get());
            event.accept(ModItems.DUMB_GUM.get());
            event.accept(ModItems.A_BOX_OF_DUMB_GUM.get());
            event.accept(ModItems.ROYAL_RATIONS.get());
        }
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(ModBlocks.YELLOW_WALL.get());
            event.accept(ModBlocks.SKELETON_BLOCK.get());
        }
        if(event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS){
            event.accept(ModBlocks.CRATE);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.FIRE_SALT.get());
        }
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.SMILER_SPAWN_EGG);
            event.accept(ModItems.WINDOW_SPAWN_EGG);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.CROWBAR);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.SMILER_TOOTH);
            event.accept(ModItems.DEATHMOTH_SCALES);
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }
}
