package net.malisis.doors.registry;

import net.malisis.doors.MalisisDoors;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MDCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MalisisDoors.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register(MalisisDoors.MOD_ID, () -> CreativeModeTab.builder()
        .icon(() -> new ItemStack(MDBlocks.WOOD_SLIDING_DOOR.get().asItem()))
        .title(Component.translatable("itemGroup." + MalisisDoors.MOD_ID))
        // Custom doors are made in the door factory
        .displayItems((parameters, output) -> MDItems.REGISTER.getEntries().stream().map(holder -> holder.get())
            .filter(item -> item != MDBlocks.CUSTOM_DOOR.get().asItem()).forEach(output::accept))
        .build());

    private MDCreativeTabs() {}
}
