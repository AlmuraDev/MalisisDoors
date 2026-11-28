package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fence gate that animates and takes the look of the blocks on both its sides (1.12.2: FenceGate CAMO, camoFenceGate). Vanilla's
 * fence gate handles placement and walls; its {@link DoorBlockEntity} runs the movement. Two gates side by side open as a double gate.
 */
public class CamoFenceGateBlock extends FenceGateBlock implements EntityBlock, IDoorBlock {
    private final DoorDescriptor defaultDescriptor;
    private final String textureName;

    public CamoFenceGateBlock(DoorDescriptor defaultDescriptor, String textureName, Properties properties) {
        // Sounds come from the descriptor
        super(properties, SoundEvents.FENCE_GATE_OPEN, SoundEvents.FENCE_GATE_CLOSE);
        this.defaultDescriptor = defaultDescriptor;
        this.textureName = textureName;
    }

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return DoorModel.FENCE_GATE;
    }

    /**
     * The gate's own texture, when the blocks on its sides don't match.
     */
    @Override
    public String getTextureName() {
        return textureName;
    }

    @Override
    public boolean hasSignal(Level level, BlockPos pos, BlockState blockState) {
        return level.hasNeighborSignal(pos);
    }

    /**
     * The gate next to this one along its length, with the same block and axis.
     */
    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        return GateLogic.findDoubleDoor(this, door);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState blockState) {
        return new DoorBlockEntity(pos, blockState);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
        return level.isClientSide() || type != MDBlockEntities.DOOR.get() ? null
            : (BlockEntityTicker<T>) (BlockEntityTicker<DoorBlockEntity>) DoorBlockEntity::serverTick;
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.INVISIBLE;
    }

    /**
     * No collision while moving or open (vanilla's open gate has none either).
     */
    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = GateLogic.getCollisionShape(level, pos);
        return shape != null ? shape : super.getCollisionShape(blockState, level, pos, context);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        InteractionResult result = GateLogic.use(blockState, level, pos, player);
        return result != null ? result : InteractionResult.PASS;
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        GateLogic.neighborChanged(blockState, level, pos);
    }
}
