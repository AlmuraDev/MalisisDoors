package net.malisis.doors.block;

import net.malisis.doors.DoorDescriptor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;

/**
 * A door made in the door factory (1.12.2: CustomDoor, customDoor): its frame and its top and bottom panels look like the blocks it
 * was made of, which its block entity keeps.
 */
public class CustomDoorBlock extends MalisisDoorBlock {
    public CustomDoorBlock(BlockSetType type, DoorDescriptor defaultDescriptor, Properties properties) {
        super(type, defaultDescriptor, "custom_door", null, properties);
    }

    @Override
    public DoorModel getDoorModel() {
        return DoorModel.CUSTOM;
    }

    /**
     * The door glows as much as the brightest block it is made of, which its block entity keeps for both halves.
     */
    @Override
    public boolean hasDynamicLightEmission(BlockState blockState) {
        return true;
    }

    @Override
    public int getLightEmission(BlockState blockState, BlockGetter level, BlockPos pos) {
        AuxiliaryLightManager lights = level.getAuxLightManager(pos);
        return lights != null ? lights.getLightAt(pos) : 0;
    }
}
