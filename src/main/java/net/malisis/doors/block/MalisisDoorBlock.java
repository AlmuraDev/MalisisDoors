package net.malisis.doors.block;

import javax.annotation.Nullable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.network.MDNetwork;
import net.malisis.doors.registry.MDBlockEntities;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A two-block door that animates (1.12.2: Door). Vanilla's door handles placement, hinges, the two halves and villagers; the bottom
 * half's {@link DoorBlockEntity} runs the movement, and the block's OPEN property follows it once the door has settled.
 * <p>
 * The block is drawn by the door renderer only; its block model just gives the breaking particles.
 */
public class MalisisDoorBlock extends DoorBlock implements EntityBlock, IDoorBlock {
    private final DoorDescriptor defaultDescriptor;
    private final String textureName;
    @Nullable
    private final String objModel;

    /**
     * @param type sounds and whether villagers and wind charges open it, like vanilla doors
     * @param defaultDescriptor how the door behaves until the door factory changes it
     * @param textureName the texture of its faces: block/[name]_upper, _lower and _side; with an OBJ model, its one texture
     * @param objModel the OBJ model it is drawn with (models/[name].obj), or null for door panels
     */
    public MalisisDoorBlock(BlockSetType type, DoorDescriptor defaultDescriptor, String textureName, @Nullable String objModel, Properties properties) {
        super(type, properties);
        this.defaultDescriptor = defaultDescriptor;
        this.textureName = textureName;
        this.objModel = objModel;
    }

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return defaultDescriptor;
    }

    @Override
    public DoorModel getDoorModel() {
        return objModel != null ? DoorModel.OBJ : DoorModel.PANELS;
    }

    @Override
    public String getTextureName() {
        return textureName;
    }

    @Nullable
    @Override
    public String getObjModel() {
        return objModel;
    }

    /**
     * Whether the door moves to the middle of the block between fences, walls, panes and bars.
     */
    protected boolean centersBetweenFences() {
        return true;
    }

    @Override
    public boolean hasSignal(Level level, BlockPos pos, BlockState blockState) {
        return DoorLogic.hasSignal(level, pos);
    }

    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        return DoorLogic.findDoubleDoor(this, door);
    }

    /**
     * Gets the door block entity, from either half (of this mod's doors or vanilla's).
     */
    @Nullable
    public static DoorBlockEntity getDoor(BlockGetter level, BlockPos pos) {
        return DoorLogic.getDoor(level, pos);
    }

    //#region Block entity

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState blockState) {
        return blockState.getValue(HALF) == DoubleBlockHalf.LOWER ? new DoorBlockEntity(pos, blockState) : null;
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
        if (level.isClientSide() || type != MDBlockEntities.DOOR.get() || blockState.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<DoorBlockEntity>) DoorBlockEntity::serverTick;
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return RenderShape.INVISIBLE;
    }

    //#end Block entity

    //#region Shapes

    /**
     * The shape follows the door's movement; it has none while moving (like 1.12.2).
     */
    @Override
    protected VoxelShape getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = DoorLogic.getShape(blockState, level, pos);
        return shape != null ? shape : super.getShape(blockState, level, pos, context);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState blockState, BlockGetter level, BlockPos pos) {
        return DoorLogic.getSupportShape(level, pos);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = DoorLogic.getCollisionShape(blockState, level, pos);
        return shape != null ? shape : super.getCollisionShape(blockState, level, pos, context);
    }

    //#end Shapes

    //#region Opening and closing

    @Override
    protected InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        InteractionResult result = DoorLogic.use(level, pos, player);
        return result != null ? result : InteractionResult.PASS;
    }

    @Override
    public void setOpen(@Nullable Entity sourceEntity, Level level, BlockState blockState, BlockPos pos, boolean shouldOpen) {
        DoorLogic.setOpen(level, pos, shouldOpen);
    }

    @Override
    protected void neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        DoorLogic.neighborChanged(this, blockState, level, pos, block, centersBetweenFences());
    }

    //#end Opening and closing
}
