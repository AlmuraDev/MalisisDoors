package net.malisis.doors.client;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.registry.MDBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The client side: the door renderers. Nothing outside this package refers to client classes, so the dedicated server never loads
 * them.
 */
@Mod(value = MalisisDoors.MOD_ID, dist = Dist.CLIENT)
public final class MalisisDoorsClient {
    public MalisisDoorsClient(IEventBus modBus) {
        modBus.addListener(MalisisDoorsClient::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(MDBlockEntities.DOOR.get(), DoorRenderer::new);
    }
}
