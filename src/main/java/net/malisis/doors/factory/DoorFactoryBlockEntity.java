package net.malisis.doors.factory;

import java.util.Map;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.registry.MDDataComponents;
import net.malisis.doors.registry.MDDataComponents.CustomDoorMaterials;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.sound.DoorSounds;
import net.malisis.doors.vanilla.VanillaDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The door factory (1.12.2: DoorFactoryTileEntity): makes custom doors from a frame block and two materials, or gives doors new
 * settings. It keeps its slots and settings, and sends them to clients for the screen.
 */
public class DoorFactoryBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int FRAME = 0, TOP = 1, BOTTOM = 2, EDIT = 3, OUTPUT = 4, SLOTS = 5;

    /** Items that stand for a block they can't place (1.12.2: CustomDoorItem.itemsAllowed). */
    private static final Map<Item, Block> MATERIAL_ITEMS = Map.of(
        Items.FLINT_AND_STEEL, Blocks.FIRE,
        Items.ENDER_PEARL, Blocks.NETHER_PORTAL,
        Items.WATER_BUCKET, Blocks.WATER,
        Items.LAVA_BUCKET, Blocks.LAVA);

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private FactorySettings settings = FactorySettings.DEFAULT;

    public DoorFactoryBlockEntity(BlockPos pos, BlockState blockState) {
        super(MDBlockEntities.DOOR_FACTORY.get(), pos.immutable(), blockState);
    }

    public FactorySettings getSettings() {
        return settings;
    }

    public void setSettings(FactorySettings settings) {
        this.settings = settings;
        sync();
    }

    //#region Doors

    /**
     * Whether an item can be a custom door's frame (any block drawn as a model) or material (also fire, portals, water and lava).
     */
    public static boolean canBeUsedForDoor(ItemStack itemStack, boolean frame) {
        return getMaterial(itemStack, frame) != null;
    }

    @Nullable
    private static BlockState getMaterial(ItemStack itemStack, boolean frame) {
        if (!frame && MATERIAL_ITEMS.containsKey(itemStack.getItem())) {
            return MATERIAL_ITEMS.get(itemStack.getItem()).defaultBlockState();
        }
        if (!(itemStack.getItem() instanceof BlockItem blockItem) || blockItem.getBlock() instanceof EntityBlock) {
            return null;
        }
        BlockState blockState = blockItem.getBlock().defaultBlockState();
        return blockState.getRenderShape() == RenderShape.MODEL ? blockState : null;
    }

    /**
     * Whether an item is a door the factory can modify: one of the mod's animated doors, gates, trapdoors and hatches, or a vanilla
     * door, trapdoor or fence gate (animated through mixins). Other mods' doors look like door blocks too, but aren't animated.
     */
    public static boolean isEditable(ItemStack itemStack) {
        if (!(itemStack.getItem() instanceof BlockItem blockItem) || !(blockItem.getBlock() instanceof IDoorBlock)) {
            return false;
        }
        Block block = blockItem.getBlock();
        return VanillaDoors.isAnimated(block) || BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(MalisisDoors.MOD_ID);
    }

    /**
     * Gets a door block's settings before any change: its own, or a vanilla door's.
     */
    private static DoorDescriptor getDefaultDescriptor(Block block) {
        if (block instanceof IDoorBlock doorBlock) {
            return doorBlock.getDefaultDescriptor();
        }
        boolean metal = block instanceof DoorBlock door && !door.type().canOpenByHand();
        return new DoorDescriptor().setSound(metal ? DoorSounds.IRON_DOOR : DoorSounds.VANILLA_DOOR);
    }

    /**
     * Gets why the factory can't make or modify doors right now, for the player (1.12.2: getCreateProblem).
     *
     * @return the translation key of the reason, null if it can
     */
    @Nullable
    public static String getCreateProblem(FactorySettings settings, Container items) {
        ItemStack output = items.getItem(OUTPUT);
        if (settings.create()) {
            if (items.getItem(FRAME).isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.no_frame";
            }
            if (items.getItem(TOP).isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.no_top_material";
            }
            if (items.getItem(BOTTOM).isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.no_bottom_material";
            }
            if (!DoorMovements.isDoorMovement(settings.movement())) {
                return "gui.malisisdoors.door_factory.problem.no_movement";
            }
            if (settings.sound().isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.no_sound";
            }
            if (settings.openingTime() <= 0) {
                return "gui.malisisdoors.door_factory.problem.no_opening_time";
            }
            ItemStack door = makeCustomDoor(settings, items);
            if (door.isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.invalid_materials";
            }
            if (!output.isEmpty() && (output.getCount() >= output.getMaxStackSize() || !ItemStack.isSameItemSameComponents(door, output))) {
                return "gui.malisisdoors.door_factory.problem.output_full";
            }
        } else {
            if (items.getItem(EDIT).isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.no_door_to_modify";
            }
            // The modified doors replace the whole output: wait until it's taken, so nothing is lost
            if (!output.isEmpty()) {
                return "gui.malisisdoors.door_factory.problem.output_not_empty";
            }
            if (settings.openingTime() <= 0) {
                return "gui.malisisdoors.door_factory.problem.no_opening_time";
            }
        }
        return null;
    }

    private static ItemStack makeCustomDoor(FactorySettings settings, Container items) {
        BlockState frame = getMaterial(items.getItem(FRAME), true);
        BlockState top = getMaterial(items.getItem(TOP), false);
        BlockState bottom = getMaterial(items.getItem(BOTTOM), false);
        if (frame == null || top == null || bottom == null) {
            return ItemStack.EMPTY;
        }
        ItemStack door = new ItemStack(MDBlocks.CUSTOM_DOOR.get());
        door.set(MDDataComponents.CUSTOM_DOOR.get(), new CustomDoorMaterials(frame, top, bottom));
        door.set(MDDataComponents.DOOR_SETTINGS.get(), settings.apply(MDBlocks.CUSTOM_DOOR.get().getDefaultDescriptor(), true));
        return door;
    }

    /**
     * Makes a custom door from the materials, or gives the doors in the edit slot the settings (server only).
     */
    public void createDoor() {
        if (level == null || level.isClientSide() || getCreateProblem(settings, this) != null) {
            return;
        }
        if (settings.create()) {
            ItemStack door = makeCustomDoor(settings, this);
            removeItem(FRAME, 1);
            removeItem(TOP, 1);
            removeItem(BOTTOM, 1);
            ItemStack output = items.get(OUTPUT);
            if (output.isEmpty()) {
                items.set(OUTPUT, door);
            } else {
                output.grow(1);
            }
        } else {
            ItemStack doors = items.get(EDIT);
            items.set(EDIT, ItemStack.EMPTY);
            items.set(OUTPUT, modify(doors));
        }
        setChanged();
    }

    /**
     * Gives doors the settings: two-block doors can also take another movement and pairing; big doors, gates, trapdoors and hatches
     * keep their own. Wooden 3x3 doors also take the wood.
     */
    private ItemStack modify(ItemStack doors) {
        Block block = ((BlockItem) doors.getItem()).getBlock();
        DoorDescriptor defaults = getDefaultDescriptor(block);
        DoorDescriptor own = doors.getOrDefault(MDDataComponents.DOOR_SETTINGS.get(), defaults);
        // Two-block doors that move as doors (the mod's and vanilla's, not the saloon or reinforced door) can also take another
        // movement and pairing
        DoorDescriptor descriptor = settings.apply(own, block instanceof DoorBlock && DoorMovements.isDoorMovement(defaults.getMovementId()));
        if (descriptor.equals(defaults)) {
            doors.remove(MDDataComponents.DOOR_SETTINGS.get());
        } else {
            doors.set(MDDataComponents.DOOR_SETTINGS.get(), descriptor);
        }
        if (block instanceof BigDoorBlock bigDoor && bigDoor.isWooden()) {
            if (settings.wood().isEmpty()) {
                doors.remove(MDDataComponents.DOOR_WOOD.get());
            } else {
                doors.set(MDDataComponents.DOOR_WOOD.get(), settings.wood());
            }
        }
        return doors;
    }

    //#end Doors

    //#region Container

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, count);
        if (!removed.isEmpty()) {
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack itemStack) {
        items.set(slot, itemStack);
        itemStack.limitSize(getMaxStackSize(itemStack));
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.malisisdoors.door_factory");
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new DoorFactoryMenu(containerId, inventory, this, worldPosition);
    }

    //#end Container

    //#region Saving and syncing

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items.clear();
        ContainerHelper.loadAllItems(input, items);
        settings = input.read("settings", FactorySettings.CODEC).orElse(FactorySettings.DEFAULT);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.store("settings", FactorySettings.CODEC, settings);
    }

    /**
     * The client builds its menu from the factory's position.
     */
    @Override
    public void writeClientSideData(ServerPlayer player, AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(worldPosition);
    }

    /**
     * Clients get the settings, for the screen (the slots come through the menu).
     */
    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.store("settings", FactorySettings.CODEC, settings);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState blockState = getBlockState();
            level.sendBlockUpdated(worldPosition, blockState, blockState, Block.UPDATE_CLIENTS);
        }
    }

    //#end Saving and syncing
}
