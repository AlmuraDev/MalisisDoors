package net.malisis.doors.blockentity;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.DoorState;
import net.malisis.doors.block.CustomDoorBlock;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.block.IMultiDoorBlock;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.registry.MDDataComponents;
import net.malisis.doors.registry.MDDataComponents.CustomDoorMaterials;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.malisis.doors.sound.IDoorSound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;

/**
 * An animated door, trapdoor or fence gate, on its (bottom) block (1.12.2: DoorTileEntity): its settings, where it is in its movement,
 * and when the movement started. The server runs the movement and sends each change to clients, which play the animation from their
 * own clock.
 * <p>
 * Saved with the 1.12.2 keys (the descriptor's, plus state and centered), and backward for saloon doors.
 */
public class DoorBlockEntity extends BlockEntity {
    /** The area where players open a door with proximity detection, for a door facing south (1.12.2: DETECT). */
    private static final AABB DETECT = new AABB(0, 0, -1, 1, 2, 3);

    private DoorDescriptor descriptor;
    private DoorState state = DoorState.CLOSED;
    private boolean centered;
    private boolean backward;
    /** The block a big door's frame is made of, null for none (1.12.2: frameState). */
    @Nullable
    private BlockState frame;
    /** The wood a wooden 3x3 door is shown in, null for its own (1.12.2: wood). */
    @Nullable
    private String wood;
    /** What a custom door is made of, null for other doors (1.12.2: CustomDoorTileEntity). */
    @Nullable
    private CustomDoorMaterials materials;
    private boolean powered;
    /** The game time when the current movement started, as if it had started from fully closed or open. */
    private long movementStart = Long.MIN_VALUE;

    public DoorBlockEntity(BlockPos pos, BlockState blockState) {
        // Client chunk packets can pass a shared mutable position
        super(MDBlockEntities.DOOR.get(), pos.immutable(), blockState);
        descriptor = blockState.getBlock() instanceof IDoorBlock door ? door.getDefaultDescriptor().copy() : new DoorDescriptor();
        if (blockState.hasProperty(BlockStateProperties.OPEN) && blockState.getValue(BlockStateProperties.OPEN)) {
            state = DoorState.OPENED;
        }
    }

    @Nullable
    public BlockState getFrame() {
        return frame;
    }

    public void setFrame(@Nullable BlockState frame) {
        this.frame = frame;
        sync();
    }

    @Nullable
    public String getWood() {
        return wood;
    }

    public void setWood(@Nullable String wood) {
        this.wood = wood;
        sync();
    }

    /**
     * Big doors keep their frame and wood on their item: placing the item gives them to the door, breaking it gives them back.
     */
    @Nullable
    public CustomDoorMaterials getMaterials() {
        return materials;
    }

    /**
     * Doors keep their settings (if the door factory changed them), a big door its frame and wood, and a custom door its materials, on
     * their item: placing the item gives them to the door, breaking it gives them back.
     */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        frame = components.get(MDDataComponents.FRAME.get());
        wood = components.get(MDDataComponents.DOOR_WOOD.get());
        materials = components.get(MDDataComponents.CUSTOM_DOOR.get());
        DoorDescriptor settings = components.get(MDDataComponents.DOOR_SETTINGS.get());
        if (settings != null) {
            descriptor = settings.copy();
        }
        checkMovement();
        updateLight();
    }

    /**
     * A block only moves as it can: one the door factory once gave a movement that doesn't fit it (a trapdoor's on a door, a door's on
     * the saloon door) goes back to its own.
     */
    private void checkMovement() {
        if (getBlockState().getBlock() instanceof IDoorBlock block) {
            String own = block.getDefaultDescriptor().getMovementId();
            if (!DoorMovements.fits(own, descriptor.getMovementId())) {
                descriptor.setMovement(own);
            }
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        updateLight();
    }

    /**
     * A custom door glows as much as the brightest block it is made of, both halves (1.12.2: lava made it glow).
     */
    private void updateLight() {
        if (level == null || !(getBlockState().getBlock() instanceof CustomDoorBlock)) {
            return;
        }
        int light = materials == null ? 0 : Math.max(materials.frame().getLightEmission(),
            Math.max(materials.top().getLightEmission(), materials.bottom().getLightEmission()));
        for (BlockPos pos : List.of(worldPosition, worldPosition.above())) {
            AuxiliaryLightManager lights = level.getAuxLightManager(pos);
            if (lights != null && lights.getLightAt(pos) != light) {
                lights.setLightAt(pos, light);
            }
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (frame != null) {
            components.set(MDDataComponents.FRAME.get(), frame);
        }
        if (wood != null) {
            components.set(MDDataComponents.DOOR_WOOD.get(), wood);
        }
        if (materials != null) {
            components.set(MDDataComponents.CUSTOM_DOOR.get(), materials);
        }
        // Unchanged doors drop without settings, so they still stack with new ones
        if (getBlockState().getBlock() instanceof IDoorBlock block && !descriptor.equals(block.getDefaultDescriptor())) {
            components.set(MDDataComponents.DOOR_SETTINGS.get(), descriptor.copy());
        }
    }

    /**
     * Whether a saloon door swings away from the side it was pushed from, rather than towards it.
     */
    public boolean isBackward() {
        return backward;
    }

    public void setBackward(boolean backward) {
        this.backward = backward;
    }

    public DoorDescriptor getDescriptor() {
        return descriptor;
    }

    public void setDescriptor(DoorDescriptor descriptor) {
        this.descriptor = descriptor;
        setChanged();
    }

    public IDoorMovement getMovement() {
        return descriptor.getMovement();
    }

    public DoorState getState() {
        return state;
    }

    public boolean isMoving() {
        return state.isMoving();
    }

    public boolean isOpened() {
        return state == DoorState.OPENED;
    }

    public boolean isCentered() {
        return centered;
    }

    public Direction getFacing() {
        BlockState blockState = getBlockState();
        return blockState.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? blockState.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.SOUTH;
    }

    public boolean isHingeLeft() {
        BlockState blockState = getBlockState();
        return blockState.hasProperty(DoorBlock.HINGE) && blockState.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT;
    }

    /**
     * How far the door is open, for the animation: 0 closed, 1 open.
     *
     * @param partialTick the part of the tick being drawn
     */
    public float getOpenProgress(float partialTick) {
        if (!state.isMoving()) {
            return state == DoorState.OPENED ? 1 : 0;
        }
        // Loaded halfway through a movement: shown where it is going
        float elapsed = level == null || movementStart == Long.MIN_VALUE ? Float.MAX_VALUE : level.getGameTime() - movementStart + partialTick;
        float progress = Math.clamp(elapsed / Math.max(1, descriptor.getOpeningTime()), 0F, 1F);
        return state == DoorState.OPENING ? progress : 1 - progress;
    }

    //#region Opening and closing

    public void openOrClose() {
        if (state.isOpenOrOpening()) {
            close();
        } else {
            open();
        }
    }

    public boolean open() {
        if (state.isOpenOrOpening()) {
            return false;
        }
        // Found before moving: a double door matches while both are in the same state
        DoorBlockEntity other = getDoubleDoor();
        setDoorState(DoorState.OPENING);
        if (other != null) {
            other.setDoorState(DoorState.OPENING);
        }
        return true;
    }

    public boolean close() {
        if (!state.isOpenOrOpening()) {
            return false;
        }
        DoorBlockEntity other = getDoubleDoor();
        setDoorState(DoorState.CLOSING);
        if (other != null) {
            other.setDoorState(DoorState.CLOSING);
        }
        return true;
    }

    /**
     * Moves the door to a new state (server only): starts or reverses the movement, or settles it and opens or closes the block.
     */
    public void setDoorState(DoorState newState) {
        if (state == newState || level == null || level.isClientSide()) {
            return;
        }
        DoorState oldState = state;
        state = newState;
        if (newState.isMoving()) {
            movementStart = startOfMovement(oldState, level.getGameTime());
        } else {
            BlockState blockState = getBlockState();
            boolean open = newState == DoorState.OPENED;
            if (blockState.hasProperty(DoorBlock.OPEN) && blockState.getValue(DoorBlock.OPEN) != open) {
                // The top half copies the bottom one (DoorBlock.updateShape)
                level.setBlock(worldPosition, blockState.setValue(DoorBlock.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
            }
            level.gameEvent(null, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, worldPosition);
        }
        playSound();
        sync();
    }

    /**
     * Gets when a movement starting now started, so that reversing a movement halfway goes back from where the door is.
     */
    private long startOfMovement(DoorState oldState, long now) {
        if (oldState.isMoving() && movementStart != Long.MIN_VALUE) {
            long elapsed = Math.min(now - movementStart, descriptor.getOpeningTime());
            return now - (descriptor.getOpeningTime() - elapsed);
        }
        return now;
    }

    private void playSound() {
        IDoorSound doorSound = descriptor.getSound();
        SoundEvent sound = doorSound != null ? doorSound.getSound(state) : null;
        if (sound != null) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, 1);
        }
    }

    //#end Opening and closing

    //#region Double doors

    /**
     * Gets the door that opens and closes with this one, as its block finds it.
     */
    @Nullable
    public DoorBlockEntity getDoubleDoor() {
        if (level == null || !descriptor.isDoubleDoor() || !(getBlockState().getBlock() instanceof IDoorBlock block)) {
            return null;
        }
        return block.findDoubleDoor(this);
    }

    //#end Double doors

    //#region Redstone and neighbors

    /**
     * Reads the redstone power and opens or closes the door when it changes (server only).
     */
    public void updatePowered() {
        if (level == null || !(getBlockState().getBlock() instanceof IDoorBlock block)) {
            return;
        }
        boolean nowPowered = block.hasSignal(level, worldPosition, getBlockState());
        boolean wasPowered = powered;
        powered = nowPowered;
        if (wasPowered && !nowPowered && !isDoubleDoorPowered()) {
            close();
        } else if (!wasPowered && nowPowered) {
            open();
        }
    }

    public boolean isPowered() {
        return powered;
    }

    private boolean isDoubleDoorPowered() {
        DoorBlockEntity other = getDoubleDoor();
        return other != null && other.isPowered();
    }

    /**
     * Whether the door can be opened or closed by a player's hand, according to its redstone behavior and digicode.
     */
    public boolean canUseByHand() {
        RedstoneBehavior behavior = descriptor.getRedstoneBehavior();
        if (behavior == RedstoneBehavior.REDSTONE_ONLY) {
            return false;
        }
        if (behavior == RedstoneBehavior.REDSTONE_LOCK) {
            DoorBlockEntity other = getDoubleDoor();
            return !isBlockPowered() && (other == null || !other.isBlockPowered());
        }
        return true;
    }

    /**
     * Whether either half gets redstone power, as the block saw it last.
     */
    private boolean isBlockPowered() {
        BlockState blockState = getBlockState();
        return blockState.hasProperty(DoorBlock.POWERED) && blockState.getValue(DoorBlock.POWERED);
    }

    /**
     * Whether redstone opens and closes the door.
     */
    public boolean reactsToRedstone() {
        RedstoneBehavior behavior = descriptor.getRedstoneBehavior();
        return behavior != RedstoneBehavior.HAND_ONLY && behavior != RedstoneBehavior.REDSTONE_LOCK && !descriptor.hasCode();
    }

    /**
     * Moves the door to the middle of the block when it sits between fences, walls, panes or bars, like them (and its double door).
     */
    public void updateCentered() {
        if (level == null) {
            return;
        }
        boolean center = shouldCenter();
        DoorBlockEntity other = getDoubleDoor();
        if (other != null) {
            center |= other.shouldCenter();
            other.setCentered(center);
        }
        setCentered(center);
    }

    private boolean shouldCenter() {
        Direction side = getFacing().getClockWise();
        return isCenterBlock(level.getBlockState(worldPosition.relative(side))) || isCenterBlock(level.getBlockState(worldPosition.relative(side.getOpposite())));
    }

    /**
     * Blocks a door between them is centered for (1.12.2: iron bars, walls, fences and glass panes).
     */
    public static boolean isCenterBlock(BlockState blockState) {
        return blockState.getBlock() instanceof IronBarsBlock || blockState.getBlock() instanceof WallBlock || blockState.getBlock() instanceof FenceBlock;
    }

    private void setCentered(boolean center) {
        if (centered != center) {
            centered = center;
            sync();
        }
    }

    //#end Redstone and neighbors

    //#region Ticking

    /** Whether the door's parts were checked since it loaded. */
    private boolean partsChecked;

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, DoorBlockEntity door) {
        door.serverTick();
    }

    private void serverTick() {
        if (!partsChecked) {
            // A big door or hatch converted from 1.12.2 gets its parts on its first tick (not while its chunk loads)
            partsChecked = true;
            if (getBlockState().getBlock() instanceof IMultiDoorBlock multiDoor) {
                multiDoor.restoreParts(level, worldPosition, getBlockState());
            }
        }
        long now = level.getGameTime();
        // A door loaded halfway through a movement, or whose block was changed: settle the block
        if (movementStart == Long.MIN_VALUE && state.isMoving()) {
            movementStart = now;
        }
        if (state.isMoving() && now - movementStart > descriptor.getOpeningTime()) {
            setDoorState(state == DoorState.CLOSING ? DoorState.CLOSED : DoorState.OPENED);
        }
        if (descriptor.hasProximityDetection() && (hasPlayer() || doubleDoorHasPlayer())) {
            open();
            return;
        }
        if (descriptor.getAutoCloseTime() > 0 && state.isOpenOrOpening() && now - movementStart > descriptor.getAutoCloseTime()) {
            close();
        }
    }

    private boolean hasPlayer() {
        AABB area = getBlockState().getBlock() instanceof IDoorBlock block ? block.getDetectionArea(this) : null;
        if (area == null) {
            area = DoorShapes.rotate(DETECT, getFacing().getOpposite()).move(worldPosition);
        }
        return !level.getEntitiesOfClass(Player.class, area, player -> !player.isSpectator()).isEmpty();
    }

    private boolean doubleDoorHasPlayer() {
        DoorBlockEntity other = getDoubleDoor();
        return other != null && other.hasPlayer();
    }

    //#end Ticking

    //#region Saving and syncing

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        DoorState oldState = state;
        descriptor.read(input);
        checkMovement();
        DoorState newState = DoorState.byOrdinal(input.getIntOr("state", state.ordinal()));
        centered = input.getBooleanOr("centered", false);
        backward = input.getBooleanOr("backward", false);
        frame = input.read("frame", BlockState.CODEC).orElse(null);
        wood = input.getString("wood").orElse(null);
        materials = input.read("materials", CustomDoorMaterials.CODEC).orElse(null);
        // Chunks load block entities before they have a level (see setLevel): a movement is then played from its start
        if (level != null && level.isClientSide() && newState.isMoving() && newState != oldState) {
            movementStart = startOfMovement(oldState, level.getGameTime());
        } else if (newState.isMoving()) {
            movementStart = Long.MIN_VALUE;
        }
        state = newState;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        descriptor.write(output);
        output.putInt("state", state.ordinal());
        output.putBoolean("centered", centered);
        output.putBoolean("backward", backward);
        if (frame != null) {
            output.store("frame", BlockState.CODEC, frame);
        }
        if (wood != null) {
            output.putString("wood", wood);
        }
        if (materials != null) {
            output.store("materials", CustomDoorMaterials.CODEC, materials);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Saves the door and sends it to clients.
     */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState blockState = getBlockState();
            level.sendBlockUpdated(worldPosition, blockState, blockState, Block.UPDATE_CLIENTS);
        }
    }

    //#end Saving and syncing
}
