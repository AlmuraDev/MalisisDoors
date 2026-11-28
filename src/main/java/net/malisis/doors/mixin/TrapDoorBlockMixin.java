package net.malisis.doors.mixin;

import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.block.TrapDoorLogic;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.registry.MDBlockEntities;
import net.malisis.doors.vanilla.BlockSetTyped;
import net.malisis.doors.vanilla.VanillaDoors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Animates vanilla trapdoors (1.12.2 replaced them with VanillaTrapDoor): they get a door block entity, which swings them open and is
 * drawn by the door renderer. Other mods' trapdoors, and this mod's sliding trapdoor (which overrides all this), are left alone.
 */
@Mixin(TrapDoorBlock.class)
public abstract class TrapDoorBlockMixin extends Block implements EntityBlock, IDoorBlock, BlockSetTyped {
    private TrapDoorBlockMixin(Properties properties) {
        super(properties);
    }

    @Shadow
    protected abstract BlockSetType getType();

    @Override
    public BlockSetType malisisdoors$getBlockSetType() {
        return getType();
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
        return level.hasNeighborSignal(pos);
    }

    @Nullable
    @Override
    public DoorBlockEntity findDoubleDoor(DoorBlockEntity door) {
        return null;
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
     * A copper trapdoor keeps its block entity, and its factory settings, as it oxidizes or is waxed or scraped (the block changes).
     */
    @Override
    protected boolean shouldChangedStateKeepBlockEntity(BlockState oldState) {
        return VanillaDoors.isAnimated(this) && oldState.getBlock() instanceof TrapDoorBlock && VanillaDoors.isAnimated(oldState.getBlock())
            || super.shouldChangedStateKeepBlockEntity(oldState);
    }

    @Override
    protected RenderShape getRenderShape(BlockState blockState) {
        return VanillaDoors.isAnimated(this) ? RenderShape.INVISIBLE : super.getRenderShape(blockState);
    }

    //#end Block entity

    //#region Shapes, use and redstone

    @Inject(method = "getShape", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$getShape(BlockState blockState, BlockGetter level, BlockPos pos, CollisionContext context,
                                       CallbackInfoReturnable<VoxelShape> callback) {
        VoxelShape shape = VanillaDoors.isAnimated(this) ? TrapDoorLogic.getShape(blockState, level, pos) : null;
        if (shape != null) {
            callback.setReturnValue(shape);
        }
    }

    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$use(BlockState blockState, Level level, BlockPos pos, Player player, BlockHitResult hitResult,
                                  CallbackInfoReturnable<InteractionResult> callback) {
        InteractionResult result = VanillaDoors.isAnimated(this) ? TrapDoorLogic.use(blockState, level, pos) : null;
        if (result != null) {
            callback.setReturnValue(result);
        }
    }

    @Inject(method = "onExplosionHit", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$explosionHit(BlockState blockState, ServerLevel level, BlockPos pos, Explosion explosion,
                                           BiConsumer<ItemStack, BlockPos> onHit, CallbackInfo callback) {
        // Vanilla toggles the trapdoor itself, then lets the explosion break it: the door toggles instead, and the rest stays
        if (VanillaDoors.isAnimated(this) && explosion.canTriggerBlocks() && getType().canOpenByWindCharge()
            && !blockState.getValue(TrapDoorBlock.POWERED) && TrapDoorLogic.explosionHit(level, pos)) {
            super.onExplosionHit(blockState, level, pos, explosion, onHit);
            callback.cancel();
        }
    }

    @Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
    private void malisisdoors$neighborChanged(BlockState blockState, Level level, BlockPos pos, Block block, @Nullable Orientation orientation,
                                              boolean movedByPiston, CallbackInfo callback) {
        if (VanillaDoors.isAnimated(this) && TrapDoorLogic.neighborChanged(blockState, level, pos)) {
            callback.cancel();
        }
    }

    //#end Shapes, use and redstone
}
