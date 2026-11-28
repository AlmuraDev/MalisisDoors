package net.malisis.doors;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.registry.MDCreativeTabs;
import net.malisis.doors.registry.MDDataComponents;
import net.malisis.doors.network.MDNetwork;
import net.malisis.doors.registry.MDMenus;
import net.malisis.doors.registry.MDRecipes;
import net.malisis.doors.registry.MDItems;
import net.malisis.doors.sound.DoorSounds;
import net.malisis.doors.vanilla.VanillaDoorChunks;
import net.malisis.doors.vanilla.VanillaDoorDrops;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;

@Mod(MalisisDoors.MOD_ID)
public final class MalisisDoors {
    public static final String MOD_ID = "malisisdoors";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MalisisDoors(IEventBus modBus, ModContainer container) {
        // Startup configs are read right away: whether vanilla doors animate is needed when blocks register
        container.registerConfig(ModConfig.Type.STARTUP, MDConfig.SPEC);
        MDBlocks.REGISTER.register(modBus);
        MDItems.REGISTER.register(modBus);
        MDBlockEntities.REGISTER.register(modBus);
        MDCreativeTabs.REGISTER.register(modBus);
        DoorSounds.REGISTER.register(modBus);
        MDDataComponents.REGISTER.register(modBus);
        MDRecipes.REGISTER.register(modBus);
        MDMenus.REGISTER.register(modBus);
        modBus.addListener(MDNetwork::register);
        VanillaDoorChunks.register();
        VanillaDoorDrops.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
