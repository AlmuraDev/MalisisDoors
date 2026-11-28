package net.malisis.doors.vanilla;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.MDConfig;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.block.CamoFenceGateBlock;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.block.SlidingTrapDoorBlock;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.sound.DoorSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Vanilla doors, trapdoors and fence gates animated like the mod's (1.12.2: VanillaDoor, VanillaTrapDoor and FenceGate replaced
 * them; 26.3 keeps the vanilla blocks, and mixins give them a door block entity). Only Minecraft's own blocks are animated: other
 * mods' doors, trapdoors and gates stay as they are.
 */
public final class VanillaDoors {
    private static final Map<Block, Boolean> ANIMATED = new ConcurrentHashMap<>();
    private static final Map<Block, DoorDescriptor> DESCRIPTORS = new ConcurrentHashMap<>();

    private VanillaDoors() {}

    /**
     * Whether a block is a vanilla door, trapdoor or fence gate the mod animates.
     */
    public static boolean isAnimated(Block block) {
        if (block instanceof MalisisDoorBlock || block instanceof SlidingTrapDoorBlock || block instanceof CamoFenceGateBlock) {
            return false;
        }
        if (!(block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock) || !MDConfig.animateVanillaDoors()) {
            return false;
        }
        return ANIMATED.computeIfAbsent(block, b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("minecraft"));
    }

    /**
     * Whether a block state holds a door block entity: a vanilla door's bottom half, any vanilla trapdoor or fence gate.
     */
    public static boolean holdsDoor(BlockState blockState) {
        Block block = blockState.getBlock();
        return isAnimated(block) && (!(block instanceof DoorBlock) || blockState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER);
    }

    /**
     * How a vanilla block behaves until the door factory changes it: vanilla's own speed, sounds and redstone rules.
     */
    public static DoorDescriptor getDescriptor(Block block) {
        return DESCRIPTORS.computeIfAbsent(block, VanillaDoors::createDescriptor);
    }

    private static DoorDescriptor createDescriptor(Block block) {
        DoorDescriptor descriptor = new DoorDescriptor().setOpeningTime(6);
        if (block instanceof FenceGateBlock) {
            return descriptor.setMovement(DoorMovements.FENCE_GATE).setSound(DoorSounds.FENCE_GATE);
        }
        BlockSetType type = block instanceof DoorBlock door ? door.type() : ((BlockSetTyped) block).malisisdoors$getBlockSetType();
        // Iron opens by redstone only; wood and copper by hand too
        boolean byHand = type.canOpenByHand();
        descriptor.setRedstoneBehavior(byHand ? RedstoneBehavior.STANDARD : RedstoneBehavior.REDSTONE_ONLY);
        if (block instanceof DoorBlock) {
            return descriptor.setMovement(DoorMovements.ROTATING_DOOR).setSound(byHand ? DoorSounds.VANILLA_DOOR : DoorSounds.IRON_DOOR);
        }
        return descriptor.setMovement(DoorMovements.TRAP_DOOR).setSound(byHand ? DoorSounds.WOODEN_TRAPDOOR : DoorSounds.IRON_TRAPDOOR)
            .setDoubleDoor(false);
    }

    /**
     * How the door renderer draws a vanilla block.
     */
    public static IDoorBlock.DoorModel getDoorModel(Block block) {
        return block instanceof FenceGateBlock ? IDoorBlock.DoorModel.FENCE_GATE : IDoorBlock.DoorModel.VANILLA;
    }
}
