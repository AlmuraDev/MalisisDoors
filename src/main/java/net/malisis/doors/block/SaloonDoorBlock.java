package net.malisis.doors.block;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A saloon door (1.12.2: SaloonDoorBlock): players walk through it, which swings it away from them; clicking does nothing.
 */
public class SaloonDoorBlock extends MalisisDoorBlock {
    public SaloonDoorBlock(BlockSetType type, DoorDescriptor defaultDescriptor, String textureName, String objModel, Properties properties) {
        super(type, defaultDescriptor, textureName, objModel, properties);
    }

    /**
     * It is in the middle of the block already.
     */
    @Override
    protected boolean centersBetweenFences() {
        return false;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    @Override
    protected void entityInside(BlockState blockState, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (level.isClientSide() || !(entity instanceof Player)) {
            return;
        }
        DoorBlockEntity door = getDoor(level, pos);
        if (door == null || door.isMoving()) {
            return;
        }
        boolean backward = isBehind(door, entity);
        door.setBackward(backward);
        DoorBlockEntity other = door.getDoubleDoor();
        if (other != null) {
            other.setBackward(backward);
        }
        door.openOrClose();
    }

    /**
     * Whether the entity comes from behind the door, so that it swings away from it (1.12.2: setOpenDirection).
     */
    private static boolean isBehind(DoorBlockEntity door, Entity entity) {
        BlockPos pos = door.getBlockPos();
        Direction facing = door.getFacing();
        double entityPos = facing.getAxis() == Direction.Axis.Z ? entity.getZ() : entity.getX();
        double doorPos = (facing.getAxis() == Direction.Axis.Z ? pos.getZ() : pos.getX()) + 0.5;
        // North and west compare as they are, south and east the other way round
        return facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? entityPos < doorPos : entityPos > doorPos;
    }
}
