package net.malisis.doors.vanilla;

import net.minecraft.world.level.block.state.properties.BlockSetType;

/**
 * A vanilla trapdoor's block set type, which vanilla keeps protected (added to TrapDoorBlock by a mixin).
 */
public interface BlockSetTyped {
    BlockSetType malisisdoors$getBlockSetType();
}
