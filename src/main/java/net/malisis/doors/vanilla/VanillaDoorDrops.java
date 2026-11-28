package net.malisis.doors.vanilla;

import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.registry.MDDataComponents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * A vanilla door, trapdoor or fence gate the door factory changed drops with its settings, like the mod's doors (their loot tables
 * copy them; vanilla's don't). Unchanged ones drop as usual, so they still stack.
 */
public final class VanillaDoorDrops {
    private VanillaDoorDrops() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VanillaDoorDrops::onDrops);
    }

    private static void onDrops(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof DoorBlockEntity door) || !VanillaDoors.isAnimated(event.getState().getBlock())) {
            return;
        }
        var settings = door.collectComponents().get(MDDataComponents.DOOR_SETTINGS.get());
        if (settings == null) {
            return;
        }
        Item item = event.getState().getBlock().asItem();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(item)) {
                stack.set(MDDataComponents.DOOR_SETTINGS.get(), settings);
                return;
            }
        }
    }
}
