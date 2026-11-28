package net.malisis.doors.block;

import net.malisis.doors.DoorDescriptor;
import net.minecraft.world.level.block.state.properties.BlockSetType;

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
}
