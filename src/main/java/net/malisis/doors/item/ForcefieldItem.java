package net.malisis.doors.item;

import javax.annotation.Nullable;

import net.malisis.doors.block.ForcefieldBlock;
import net.malisis.doors.registry.MDBlocks;
import net.malisis.doors.registry.MDDataComponents;
import net.malisis.doors.registry.MDDataComponents.ForcefieldStart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The forcefield controller (1.12.2: ForcefieldItem, forcefieldItem): click two corners of a flat area, within 5 seconds, to fill it
 * with a forcefield. Click a forcefield to open or close it, sneak-click to take it down. Each costs energy, which slowly refills.
 */
public class ForcefieldItem extends Item {
    public static final int MAX_ENERGY = 2000;
    private static final int CREATE_COST = 20;
    private static final int TOGGLE_COST = 5;
    /** How long the first corner is kept, in ticks. */
    private static final int START_TIMEOUT = 100;

    public ForcefieldItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int getEnergy(ItemStack itemStack) {
        return itemStack.getOrDefault(MDDataComponents.FORCEFIELD_ENERGY.get(), 0);
    }

    private static void setEnergy(ItemStack itemStack, int energy) {
        itemStack.set(MDDataComponents.FORCEFIELD_ENERGY.get(), Math.clamp(energy, 0, MAX_ENERGY));
    }

    /**
     * Pays for opening or closing a wall of a size.
     *
     * @return whether there was enough energy
     */
    public boolean toggleForcefield(ItemStack itemStack, int size) {
        return spend(itemStack, size * TOGGLE_COST);
    }

    /**
     * Pays for taking down a wall of a size.
     *
     * @return whether there was enough energy
     */
    public boolean destroyForcefield(ItemStack itemStack, int size) {
        return spend(itemStack, size * CREATE_COST);
    }

    private static boolean spend(ItemStack itemStack, int energy) {
        if (getEnergy(itemStack) < energy) {
            return false;
        }
        setEnergy(itemStack, getEnergy(itemStack) - energy);
        return true;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack itemStack = context.getItemInHand();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        ForcefieldStart start = itemStack.get(MDDataComponents.FORCEFIELD_START.get());
        if (start == null) {
            itemStack.set(MDDataComponents.FORCEFIELD_START.get(), new ForcefieldStart(pos, level.getGameTime()));
            return InteractionResult.SUCCESS;
        }
        itemStack.remove(MDDataComponents.FORCEFIELD_START.get());
        createForcefield(level, context.getPlayer(), itemStack, start.pos(), pos);
        return InteractionResult.SUCCESS;
    }

    /**
     * Fills the flat area between two corners with a forcefield, if it is flat, free, and there is enough energy.
     */
    private void createForcefield(Level level, @Nullable Player player, ItemStack itemStack, BlockPos from, BlockPos to) {
        BlockPos min = BlockPos.min(from, to), max = BlockPos.max(from, to);
        int dx = max.getX() - min.getX() + 1, dy = max.getY() - min.getY() + 1, dz = max.getZ() - min.getZ() + 1;
        Direction.Axis axis = getWallAxis(dx, dy, dz);
        if (axis == null || getEnergy(itemStack) < dx * dy * dz * CREATE_COST) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            if (!level.getBlockState(pos).canBeReplaced() || (player != null && !level.mayInteract(player, pos))) {
                return;
            }
        }
        BlockState wall = MDBlocks.FORCEFIELD.get().defaultBlockState().setValue(ForcefieldBlock.AXIS, axis);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            level.setBlock(pos, wall, Block.UPDATE_ALL);
        }
        spend(itemStack, dx * dy * dz * CREATE_COST);
    }

    /**
     * The axis of a flat area one block thick (1.12.2: getDoorSize), or null if it isn't one.
     */
    @Nullable
    private static Direction.Axis getWallAxis(int dx, int dy, int dz) {
        if (dx == 1 && dz != 1) {
            return Direction.Axis.X;
        }
        if (dy == 1) {
            return Direction.Axis.Y;
        }
        if (dz == 1 && dx != 1) {
            return Direction.Axis.Z;
        }
        return null;
    }

    /**
     * Refills (faster in creative) and forgets an old first corner.
     */
    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        ForcefieldStart start = itemStack.get(MDDataComponents.FORCEFIELD_START.get());
        if (start != null && level.getGameTime() - start.time() > START_TIMEOUT) {
            itemStack.remove(MDDataComponents.FORCEFIELD_START.get());
        }
        int energy = getEnergy(itemStack);
        if (energy < MAX_ENERGY) {
            setEnergy(itemStack, energy + (owner instanceof Player player && player.isCreative() ? 20 : 5));
        }
    }

    /**
     * Sneak-clicking a forcefield reaches it, to take it down.
     */
    @Override
    public boolean doesSneakBypassUse(ItemStack stack, LevelReader level, BlockPos pos, Player player) {
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack itemStack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack itemStack) {
        return Math.round(13F * getEnergy(itemStack) / MAX_ENERGY);
    }

    @Override
    public int getBarColor(ItemStack itemStack) {
        return 0x33CCFF;
    }
}
