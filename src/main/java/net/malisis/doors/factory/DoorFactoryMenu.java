package net.malisis.doors.factory;

import net.malisis.doors.registry.MDMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The door factory's slots (1.12.2: its MalisisInventory): frame, top and bottom materials, the doors to modify, the output, and the
 * player's inventory. The settings are not part of the menu: the screen reads them from the factory and sends changes.
 */
public class DoorFactoryMenu extends AbstractContainerMenu {
    public static final int WIDTH = 176, HEIGHT = 166;

    private final Container container;
    private final BlockPos pos;

    /**
     * The client's menu, from the factory's position the server sent.
     */
    public DoorFactoryMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(containerId, inventory, new SimpleContainer(DoorFactoryBlockEntity.SLOTS), data.readBlockPos());
    }

    public DoorFactoryMenu(int containerId, Inventory inventory, Container container, BlockPos pos) {
        super(MDMenus.DOOR_FACTORY.get(), containerId);
        this.container = container;
        this.pos = pos;
        addSlot(new MaterialSlot(container, DoorFactoryBlockEntity.FRAME, 8, 18, true));
        addSlot(new MaterialSlot(container, DoorFactoryBlockEntity.TOP, 8, 36, false));
        addSlot(new MaterialSlot(container, DoorFactoryBlockEntity.BOTTOM, 8, 54, false));
        addSlot(new Slot(container, DoorFactoryBlockEntity.EDIT, 98, 36, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack itemStack) {
                return DoorFactoryBlockEntity.isEditable(itemStack);
            }
        });
        addSlot(new Slot(container, DoorFactoryBlockEntity.OUTPUT, 152, 36, Slot.Section.RESULT) {
            @Override
            public boolean mayPlace(ItemStack itemStack) {
                return false;
            }
        });
        addStandardInventorySlots(inventory, 8, 84);
    }

    public BlockPos getPos() {
        return pos;
    }

    public Container getContainer() {
        return container;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    /**
     * Shift-click: the factory's slots go to the player's inventory, the player's items to the first factory slot taking them.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        Slot slot = slots.get(slotIndex);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int factorySlots = DoorFactoryBlockEntity.SLOTS;
        if (slotIndex < factorySlots) {
            if (!moveItemStackTo(stack, factorySlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, DoorFactoryBlockEntity.OUTPUT, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    private static class MaterialSlot extends Slot {
        private final boolean frame;

        MaterialSlot(Container container, int index, int x, int y, boolean frame) {
            super(container, index, x, y, Slot.Section.INPUT);
            this.frame = frame;
        }

        @Override
        public boolean mayPlace(ItemStack itemStack) {
            return DoorFactoryBlockEntity.canBeUsedForDoor(itemStack, frame);
        }
    }
}
