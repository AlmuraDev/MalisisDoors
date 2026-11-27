package net.malisis.doors.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.sound.DoorSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks, with the 1.12.2 names, hardness and settings. Blocks are added here as they are ported.
 */
public final class MDBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(MalisisDoors.MOD_ID);

    private static final List<DeferredBlock<MalisisDoorBlock>> DOORS = new ArrayList<>();

    public static final DeferredBlock<MalisisDoorBlock> WOOD_SLIDING_DOOR = door("wood_sliding_door", "sliding_door_wood", 2.0F, Material.WOOD,
        () -> new DoorDescriptor().setMovement(DoorMovements.SLIDING_DOOR).setSound(DoorSounds.GLASS_DOOR));
    public static final DeferredBlock<MalisisDoorBlock> IRON_SLIDING_DOOR = door("iron_sliding_door", "sliding_door_iron", 3.0F, Material.IRON,
        () -> new DoorDescriptor().setMovement(DoorMovements.SLIDING_DOOR).setSound(DoorSounds.GLASS_DOOR)
            .setRedstoneBehavior(RedstoneBehavior.REDSTONE_ONLY));
    public static final DeferredBlock<MalisisDoorBlock> JAIL_DOOR = door("jail_door", "jail_door", 5.0F, Material.IRON,
        () -> new DoorDescriptor().setMovement(DoorMovements.SLIDING_DOOR).setSound(DoorSounds.JAIL_DOOR).setOpeningTime(12)
            .setRedstoneBehavior(RedstoneBehavior.REDSTONE_ONLY));
    public static final DeferredBlock<MalisisDoorBlock> LABORATORY_DOOR = door("laboratory_door", "laboratory_door", 4.0F, Material.IRON,
        () -> new DoorDescriptor().setMovement(DoorMovements.SLIDING_UP_DOOR).setSound(DoorSounds.PNEUMATIC_DOOR).setOpeningTime(12)
            .setDoubleDoor(false));
    public static final DeferredBlock<MalisisDoorBlock> FACTORY_DOOR = door("factory_door", "factory_door", 4.0F, Material.IRON,
        () -> new DoorDescriptor().setMovement(DoorMovements.SLIDING_SPLIT_DOOR).setSound(DoorSounds.PNEUMATIC_DOOR).setOpeningTime(12));
    public static final DeferredBlock<MalisisDoorBlock> SHOJI_DOOR = door("shoji_door", "shoji_door", 1.0F, Material.PAPER,
        () -> new DoorDescriptor().setMovement(DoorMovements.SLIDING_DOOR).setSound(DoorSounds.SHOJI_DOOR).setOpeningTime(20));

    static {
        for (DyeColor color : DyeColor.values()) {
            String name = "curtain_" + legacyColorName(color);
            door(name, "curtains/" + name, 2.0F, Material.CLOTH,
                () -> new DoorDescriptor().setMovement(DoorMovements.CURTAIN).setSound(DoorSounds.SILENT_DOOR));
        }
    }

    private MDBlocks() {}

    public static List<DeferredBlock<MalisisDoorBlock>> doors() {
        return Collections.unmodifiableList(DOORS);
    }

    /**
     * 1.12.2's color names, used in the block ids (light gray was silver).
     */
    private static String legacyColorName(DyeColor color) {
        return color == DyeColor.LIGHT_GRAY ? "silver" : color.getSerializedName();
    }

    /**
     * What a door is made of (1.12.2: its Material): sounds, tools, and whether villagers open it.
     */
    private enum Material {
        WOOD(SoundType.WOOD, MapColor.WOOD, true),
        IRON(SoundType.METAL, MapColor.METAL, false),
        PAPER(SoundType.WOOL, MapColor.WOOL, true),
        CLOTH(SoundType.WOOL, MapColor.WOOL, false);

        final SoundType soundType;
        final MapColor mapColor;
        final boolean openedByMobs;

        Material(SoundType soundType, MapColor mapColor, boolean openedByMobs) {
            this.soundType = soundType;
            this.mapColor = mapColor;
            this.openedByMobs = openedByMobs;
        }

        boolean isMetal() {
            return this == IRON;
        }
    }

    /**
     * Registers a door and its item (both with the door's name, like 1.12.2).
     */
    private static DeferredBlock<MalisisDoorBlock> door(String name, String texture, float hardness, Material material, Supplier<DoorDescriptor> descriptor) {
        // Sounds come from the block set type; the door's own sounds come from its descriptor
        BlockSetType type = new BlockSetType(MalisisDoors.MOD_ID + ":" + name, material.openedByMobs, material.openedByMobs, false,
            BlockSetType.PressurePlateSensitivity.EVERYTHING, material.soundType,
            material.isMetal() ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_CLOSE,
            material.isMetal() ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.WOODEN_DOOR_OPEN,
            SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundEvents.WOODEN_TRAPDOOR_OPEN,
            SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_OFF, SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundEvents.WOODEN_BUTTON_CLICK_ON);
        DeferredBlock<MalisisDoorBlock> block = REGISTER.registerBlock(name,
            properties -> new MalisisDoorBlock(type, descriptor.get(), texture, properties), () -> properties(hardness, material));
        MDItems.REGISTER.registerItem(name, properties -> new DoubleHighBlockItem(block.get(), properties), () -> new net.minecraft.world.item.Item.Properties().useBlockDescriptionPrefix());
        DOORS.add(block);
        return block;
    }

    private static BlockBehaviour.Properties properties(float hardness, Material material) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
            .mapColor(material.mapColor)
            .strength(hardness)
            .noOcclusion()
            // The shape follows the door's block entity
            .dynamicShape()
            .pushReaction(PushReaction.POPPED);
        if (material.isMetal()) {
            properties.requiresCorrectToolForDrops();
        } else {
            properties.ignitedByLava();
        }
        return properties;
    }
}
