package net.malisis.doors.client;

import org.inspirenxe.strata.api.Strata;
import org.inspirenxe.strata.minecraft.StrataContainerScreen;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.factory.DoorFactoryMenu;
import net.malisis.doors.network.MDNetwork;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterSpecialModelRendererEvent;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * The client side: the door renderers, the made textures, and the door factory and digicode screens (on Strata). Nothing outside
 * this package refers to client classes, so the dedicated server never loads them.
 */
@Mod(value = MalisisDoors.MOD_ID, dist = Dist.CLIENT)
public final class MalisisDoorsClient {
    public MalisisDoorsClient(IEventBus modBus) {
        modBus.addListener(MalisisDoorsClient::registerRenderers);
        modBus.addListener(MalisisDoorsClient::registerSpriteSources);
        modBus.addListener(MalisisDoorsClient::registerScreens);
        modBus.addListener(MalisisDoorsClient::registerPayloadHandlers);
        modBus.addListener(MalisisDoorsClient::registerItemRenderers);
    }

    private static void registerItemRenderers(RegisterSpecialModelRendererEvent event) {
        event.register(MalisisDoors.id("obj_door"), ObjItemRenderer.Unbaked.MAP_CODEC);
        event.register(MalisisDoors.id("custom_door"), CustomDoorItemRenderer.Unbaked.MAP_CODEC);
    }

    private static void registerSpriteSources(RegisterSpriteSourcesEvent event) {
        event.register(MalisisDoors.id("planks_door"), DoorTextureSources.PlanksDoor.MAP_CODEC);
        event.register(MalisisDoors.id("stretched_door"), DoorTextureSources.StretchedDoor.MAP_CODEC);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MDBlockEntities.DOOR.get(), DoorRenderer::new);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.<DoorFactoryMenu, StrataContainerScreen<DoorFactoryMenu>>register(MDMenus.DOOR_FACTORY.get(),
            (menu, inventory, title) -> new StrataContainerScreen<>(menu, inventory, title, DoorFactoryScreen::build, DoorThemes.screens()));
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(MDNetwork.OpenDigicode.TYPE, (message, context) -> Strata.screens().open(new DigicodeScreen(message.pos()), DoorThemes.screens()));
    }
}
