package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The items, with the 1.12.2 names. Door items are registered with their doors (see {@link MDBlocks}).
 */
public final class MDItems {
    public static final DeferredRegister.Items REGISTER = DeferredRegister.createItems(MalisisDoors.MOD_ID);

    private MDItems() {}
}
