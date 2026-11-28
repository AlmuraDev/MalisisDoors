package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.item.ForcefieldItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The items, with the 1.12.2 names. Door items are registered with their doors (see {@link MDBlocks}).
 */
public final class MDItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(MalisisDoors.MOD_ID);

    /** What the rusty hatch is made with (1.12.2: rustyHandle). */
    public static final DeferredItem<Item> RUSTY_HANDLE = REGISTER.registerSimpleItem("rusty_handle");

    /** Makes, opens and takes down forcefields (1.12.2: forcefieldItem). */
    public static final DeferredItem<ForcefieldItem> FORCEFIELD_ITEM = REGISTER.registerItem("forcefield_item", ForcefieldItem::new);

    private MDItems() {}
}
