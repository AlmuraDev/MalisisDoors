package net.malisis.doors.mixin;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.block.DoorLogic;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.vanilla.VanillaDoors;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Animates vanilla doors (1.12.2 replaced them with VanillaDoor): their bottom half gets a door block entity, which moves the door
 * and is drawn by the door renderer. Other mods' doors, and this mod's own (which override all this), are left alone.
 */
@Mixin(DoorBlock.class)
public abstract class DoorBlockMixin extends Block implements EntityBlock, IDoorBlock {
    private DoorBlockMixin(Properties properties) {
        super(properties);
    }

    //#region Door block

    @Override
    public DoorDescriptor getDefaultDescriptor() {
        return VanillaDoors.getDescriptor(this);
    }

    @Override
    public DoorModel getDoorModel() {
        return VanillaDoors.getDoorModel(this);
    }

    @Override
    public String getTextureName() {
        return "";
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

    //#end Door block

    //#region Block entity

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState blockState) {
        return VanillaDoors.holdsDoor(blockState) ? new DoorBlockEntity(pos, blockState) : null;
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState blockState, BlockEntityType<T> type) {
        if (level.isClientSide() || type != MDBlockEntities.DOOR.get() || !VanillaDoors.holdsDoor(blockState)) {
            return null;
        }
        return (BlockEntityTicker<T>) (BlockEntityTicker<DoorBlockEntity>) DoorBlockEntity::serverTick;
    }

    /**
     * A copper door keeps its block entity, and its factory settings, as it oxidizes or is waxed or scraped (the block changes).
     */
    @Override
    protected boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
        return VanillaDoors.isAnimated(this) && oldState.getBlock() instanceof DoorBlock && VanillaDoors.isAnimated(oldState.getBlock())
            || super.shouldChangedStateKeepBlockEntity(oldState);
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return VanillaDoors.isAnimated(this) ? RenderShape.INVISIBLE : super.getRenderShape(blockState);
    }

    //#end Block entity

    //#region Shapes, use and redstone

    @Override
    protected VoxelShape getCollisionShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = VanillaDoors.isAnimated(this) ? DoorLogic.getCollisionShape(blockState, level, pos) : null;
        return shape != null ? shape : super.getCollisionShape(blockState, level, pos, context);
    }

    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context,
                                       CallbackInfoReturnable<VoxelShape> callback) {
        VoxelShape shape = VanillaDoors.isAnimated(this) ? DoorLogic.getShape(blockState, level, pos) : null;
        if (shape != null) {
            callback.setReturnValue(shape);
        }
    }

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$use(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult,
                                  CallbackInfoReturnable<InteractionResult> callback) {
        InteractionResult result = VanillaDoors.isAnimated(this) ? DoorLogic.use(level, pos, player) : null;
        if (result != null) {
            callback.setReturnValue(result);
        }
    }

    @Inject(method = "setOpen", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$setOpen(@Nullable Entity sourceEntity, Level level, BlockState blockState, BlockPos pos, boolean shouldOpen,
                                      CallbackInfo callback) {
        if (VanillaDoors.isAnimated(this) && DoorLogic.setOpen(level, pos, shouldOpen)) {
            callback.cancel();
        }
    }

    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
                                              boolean movedByPiston, CallbackInfo callback) {
        if (VanillaDoors.isAnimated(this) && DoorLogic.neighborChanged(this, blockState, level, pos, block, true)) {
            callback.cancel();
        }
    }

    //#end Shapes, use and redstone
}
