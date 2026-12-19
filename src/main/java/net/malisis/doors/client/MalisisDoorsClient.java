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
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

/**
 * The client side: the door renderers, the made textures, and the door factory and digicode screens (on Strata). Nothing outside
 * this package refers to client classes, so the dedicated server never loads them.
 */
@Mod(value = MalisisDoors.MOD_ID, dist = Dist.CLIENT)
public final class MalisisDoorsClient {
    public MalisisDoorsClient(IEventBus modBus) {
        modBus.addListener(MalisisDoorsClient::registerClientRegistries);
        modBus.addListener(MalisisDoorsClient::registerPayloadHandlers);
    }

    /**
     * Item renderers, sprite sources, the door renderer and the door factory screen are client registries on 26.4.
     */
    private static void registerClientRegistries(RegisterEvent event) {
        event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, helper -> {
            helper.register(MalisisDoors.id("obj_door"), ObjItemRenderer.Unbaked.MAP_CODEC);
            helper.register(MalisisDoors.id("custom_door"), CustomDoorItemRenderer.Unbaked.MAP_CODEC);
        });
        event.register(ClientRegistries.SPRITE_SOURCE_TYPE, helper -> {
            helper.register(MalisisDoors.id("planks_door"), DoorTextureSources.PlanksDoor.MAP_CODEC);
            helper.register(MalisisDoors.id("stretched_door"), DoorTextureSources.StretchedDoor.MAP_CODEC);
        });
        event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, helper -> helper.register(MDBlockEntities.DOOR.getId(),
            (BlockEntityRendererProvider<DoorBlockEntity, DoorRenderer.State>) DoorRenderer::new));
        event.register(ClientRegistries.MENU_SCREEN, helper -> helper.register(MDMenus.DOOR_FACTORY.getId(),
            (MenuScreens.ScreenConstructor<DoorFactoryMenu, StrataContainerScreen<DoorFactoryMenu>>) (menu, inventory, title) ->
                new StrataContainerScreen<>(menu, inventory, title, DoorFactoryScreen::build, DoorThemes.screens())));
    }

    private static void registerPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        event.register(MDNetwork.OpenDigicode.TYPE, (message, context) -> Strata.screens().open(new DigicodeScreen(message.pos()), DoorThemes.screens()));
    }
}
