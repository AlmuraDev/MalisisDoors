package net.malisis.doors.blockentity;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.DoorState;
import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.registry.MDBlockEntities;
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
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * The bottom half of a Malisis door (1.12.2: DoorTileEntity): its settings, where it is in its movement, and when the movement
 * started. The server runs the movement and sends each change to clients, which play the animation from their own clock.
 * <p>
 * Saved with the 1.12.2 keys (the descriptor's, plus state and centered).
 */
public class DoorBlockEntity extends BlockEntity {
    /** The area where players open a door with proximity detection, for a door facing south (1.12.2: DETECT). */
    private static final AABB DETECT = new AABB(0, 0, -1, 1, 2, 3);

    private DoorDescriptor descriptor;
    private DoorState state = DoorState.CLOSED;
    private boolean centered;
    private boolean powered;
    /** The game time when the current movement started, as if it had started from fully closed or open. */
    private long movementStart = Long.MIN_VALUE;

    public DoorBlockEntity(BlockPos pos, BlockState blockState) {
        // Client chunk packets can pass a shared mutable position
        super(MDBlockEntities.DOOR.get(), pos.immutable(), blockState);
        descriptor = blockState.getBlock() instanceof MalisisDoorBlock door ? door.getDefaultDescriptor().copy() : new DoorDescriptor();
        if (blockState.hasProperty(DoorBlock.OPEN) && blockState.getValue(DoorBlock.OPEN)) {
            state = DoorState.OPENED;
        }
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
        return blockState.hasProperty(DoorBlock.FACING) ? blockState.getValue(DoorBlock.FACING) : Direction.SOUTH;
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
        setDoorState(DoorState.OPENING);
        DoorBlockEntity other = getDoubleDoor();
        if (other != null) {
            other.setDoorState(DoorState.OPENING);
        }
        return true;
    }

    public boolean close() {
        if (!state.isOpenOrOpening()) {
            return false;
        }
        setDoorState(DoorState.CLOSING);
        DoorBlockEntity other = getDoubleDoor();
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
     * Gets the other door of a double door: on the side away from the hinge, the same block, facing and movement, opposite hinge.
     */
    @Nullable
    public DoorBlockEntity getDoubleDoor() {
        if (level == null || !descriptor.isDoubleDoor()) {
            return null;
        }
        Direction side = getFacing().getCounterClockWise();
        if (isHingeLeft()) {
            side = side.getOpposite();
        }
        DoorBlockEntity other = MalisisDoorBlock.getDoor(level, worldPosition.relative(side));
        return isMatchingDoubleDoor(other) ? other : null;
    }

    private boolean isMatchingDoubleDoor(@Nullable DoorBlockEntity other) {
        return other != null
            && other.getBlockState().getBlock() == getBlockState().getBlock()
            && other.getFacing() == getFacing()
            && other.getMovement() == getMovement()
            && other.state.isOpenOrOpening() == state.isOpenOrOpening()
            && other.isHingeLeft() != isHingeLeft();
    }

    //#end Double doors

    //#region Redstone and neighbors

    /**
     * Reads the redstone power of both halves and opens or closes the door when it changes (server only).
     */
    public void updatePowered() {
        if (level == null) {
            return;
        }
        boolean nowPowered = level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(worldPosition.above());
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
    private static boolean isCenterBlock(BlockState blockState) {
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

    public static void serverTick(Level level, BlockPos pos, BlockState blockState, DoorBlockEntity door) {
        door.serverTick();
    }

    private void serverTick() {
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
        AABB area = DoorShapes.rotate(DETECT, getFacing().getOpposite()).move(worldPosition);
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
        DoorState newState = DoorState.byOrdinal(input.getIntOr("state", state.ordinal()));
        centered = input.getBooleanOr("centered", false);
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
