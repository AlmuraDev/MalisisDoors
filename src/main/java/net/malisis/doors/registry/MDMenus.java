package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.factory.DoorFactoryMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MDMenus {
    public static final DeferredRegister<MenuType<?>> REGISTER = DeferredRegister.create(Registries.MENU, MalisisDoors.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<DoorFactoryMenu>> DOOR_FACTORY = REGISTER.register("door_factory",
        () -> IMenuTypeExtension.create(DoorFactoryMenu::new));

    private MDMenus() {}
}
