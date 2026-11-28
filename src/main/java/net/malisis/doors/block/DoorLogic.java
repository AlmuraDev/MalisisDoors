package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.network.MDNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * How an animated two-block door behaves, for the mod's doors ({@link MalisisDoorBlock}) and vanilla's (through a mixin). Each method
 * returns null, or false, when the door has no block entity, so the block falls back to vanilla's behavior.
 */
public final class DoorLogic {
    private DoorLogic() {}

    /**
     * Gets the door block entity, from either half.
     */
    @Nullable
    public static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        if (!(blockState.getBlock() instanceof DoorBlock)) {
            return null;
        }
        if (blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
        }
        return level.getBlockEntity(pos) instanceof DoorBlockEntity door ? door : null;
    }

    /**
     * The shape follows the door's movement; it has none while moving (like 1.12.2).
     */
    @Nullable
    public static VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return null;
        }
        if (door.isMoving()) {
            return Shapes.empty();
        }
        IDoorMovement movement = door.getMovement();
        boolean top = blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
        return DoorShapes.toShape(door.isOpened() ? movement.getOpenBox(door, top) : movement.getClosedBox(door, top),
            blockState.getValue(DoorBlock.FACING), door.isCentered());
    }

    /**
     * Some open doors keep their outline, to be clicked shut, but let entities through: none then, else null for the usual one.
     */
    @Nullable
    public static VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door != null && door.isOpened() && !door.isMoving()
            && !door.getMovement().hasOpenCollision(door, blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER)) {
            return Shapes.empty();
        }
        return null;
    }

    @Nullable
    public static InteractionResult use(Level level, BlockPos pos, Player player) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return null;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        // Digicode doors open with their code: the player gets the digicode
        if (door.getDescriptor().hasCode() && !door.isOpened()) {
            if (player instanceof ServerPlayer serverPlayer) {
                PacketDistributor.sendToPlayer(serverPlayer, new MDNetwork.OpenDigicode(door.getBlockPos()));
            }
            return InteractionResult.SUCCESS;
        }
        if (door.canUseByHand()) {
            door.openOrClose();
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Villagers, raiders and wind charges (1.12.2: toggleDoor).
     *
     * @return whether the door has a block entity (it handled it)
     */
    public static boolean setOpen(Level level, BlockPos pos, boolean shouldOpen) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return false;
        }
        if (level.isClientSide() || door.getDescriptor().hasCode() || !door.canUseByHand()) {
            return true;
        }
        if (shouldOpen) {
            door.open();
        } else {
            door.close();
        }
        return true;
    }

    /**
     * Redstone, and centering between fences.
     *
     * @param self the door block
     * @param block the block that changed next to it
     * @param centers whether the door moves to the middle of the block between fences, walls, panes and bars
     * @return whether the door has a block entity (it handled it)
     */
    public static boolean neighborChanged(Block self, BlockState blockState, Level level, BlockPos pos, Block block, boolean centers) {
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        boolean signal = level.hasNeighborSignal(pos)
            || level.hasNeighborSignal(pos.relative(blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN));
        if (!self.defaultBlockState().is(block) && signal != blockState.getValue(DoorBlock.POWERED)) {
            // The other half copies the change (DoorBlock.updateShape)
            level.setBlock(pos, blockState.setValue(DoorBlock.POWERED, signal), Block.UPDATE_CLIENTS);
            if (door.reactsToRedstone()) {
                door.updatePowered();
            }
        }
        if (centers) {
            door.updateCentered();
        }
        return true;
    }

    /** The support face given to a side next to a fence, pane, wall or bars. */
    private static final double SUPPORT = 1 / 16D;

    /**
     * Fences, panes, walls and bars connect to the door: its sides next to one hold them up (1.12.2: isSideSolid for those blocks).
     * The rest of the door gives no support.
     */
    public static VoxelShape getSupportShape(BlockGetter level, BlockPos pos) {
        VoxelShape shape = Shapes.empty();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (DoorBlockEntity.isCenterBlock(level.getBlockState(pos.relative(side)))) {
                double x0 = side == Direction.EAST ? 1 - SUPPORT : 0, x1 = side == Direction.WEST ? SUPPORT : 1;
                double z0 = side == Direction.SOUTH ? 1 - SUPPORT : 0, z1 = side == Direction.NORTH ? SUPPORT : 1;
                shape = Shapes.or(shape, Shapes.box(x0, 0, z0, x1, 1, z1));
            }
        }
        return shape;
    }

    public static boolean hasSignal(Level level, BlockPos pos) {
        return level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above());
    }

    /**
     * The other door of a double door: on the side away from the hinge, the same block, facing and movement, opposite hinge.
     */
    @Nullable
    public static DoorBlockEntity findDoubleDoor(Block self, DoorBlockEntity door) {
        Direction side = door.getFacing().getCounterClockWise();
        if (door.isHingeLeft()) {
            side = side.getOpposite();
        }
        DoorBlockEntity other = getDoor(door.getLevel(), door.getBlockPos().relative(side));
        return other != null
            && other.getBlockState().getBlock() == self
            && other.getFacing() == door.getFacing()
            && other.getMovement() == door.getMovement()
            && other.getState().isOpenOrOpening() == door.getState().isOpenOrOpening()
            && other.isHingeLeft() != door.isHingeLeft() ? other : null;
    }
}
