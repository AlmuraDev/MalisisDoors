package net.malisis.doors.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.MalisisDoors;
import javax.annotation.Nullable;

import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.block.CamoFenceGateBlock;
import net.malisis.doors.block.CustomDoorBlock;
import net.malisis.doors.factory.DoorFactoryBlock;
import net.malisis.doors.block.DoorPartBlock;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.block.ForcefieldBlock;
import net.malisis.doors.block.GarageDoorBlock;
import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.block.RustyHatchBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.malisis.doors.block.SaloonDoorBlock;
import net.malisis.doors.block.SlidingTrapDoorBlock;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.movement.HitechDoorMovement;
import net.malisis.doors.sound.DoorSounds;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The blocks, with the 1.12.2 names (lowercased where 1.12.2 used camel case), hardness and settings. Blocks are added here as they
 * are ported.
 */
public final class MDBlocks {
    public static final DeferredRegister.Blocks REGISTER = DeferredRegister.createBlocks(MalisisDoors.MOD_ID);

    /** Every block animated by a door block entity. */
    private static final List<DeferredBlock<? extends Block>> ANIMATED = new ArrayList<>();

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

    // 1.12.2: saloon
    public static final DeferredBlock<MalisisDoorBlock> SALOON = animated("saloon", 2.5F, Material.WOOD,
        properties -> new SaloonDoorBlock(setType(Material.WOOD), new DoorDescriptor().setMovement(DoorMovements.SALOON_DOOR)
            .setSound(DoorSounds.SILENT_DOOR).setOpeningTime(40), "saloon_door", "saloon_door", properties), true);
    // 1.12.2: verticalHatch (the reinforced door)
    public static final DeferredBlock<MalisisDoorBlock> VERTICAL_HATCH = animated("vertical_hatch", 3.5F, Material.IRON,
        properties -> new MalisisDoorBlock(setType(Material.IRON), new DoorDescriptor().setMovement(DoorMovements.VERTICAL_HATCH)
            .setSound(DoorSounds.RUSTY_HATCH).setOpeningTime(60).setDoubleDoor(false), "vertical_hatch", "vertical_hatch", properties), true);
    public static final DeferredBlock<SlidingTrapDoorBlock> SLIDING_TRAPDOOR = animated("sliding_trapdoor", 4.0F, Material.IRON,
        properties -> new SlidingTrapDoorBlock(setType(Material.IRON), new DoorDescriptor()
            .setMovement(DoorMovements.SLIDING_TRAPDOOR).setSound(DoorSounds.PNEUMATIC_DOOR).setOpeningTime(12).setDoubleDoor(false),
            "sliding_trapdoor", properties), false);
    // 1.12.2: camoFenceGate
    public static final DeferredBlock<CamoFenceGateBlock> CAMO_FENCE_GATE = animated("camo_fence_gate", 2.0F, Material.WOOD,
        properties -> new CamoFenceGateBlock(new DoorDescriptor().setMovement(DoorMovements.FENCE_GATE).setSound(DoorSounds.FENCE_GATE),
            "camo_fencegate", properties.sound(BlockSoundSets.WOOD).explosionResistance(5.0F)), false);

    /** The other blocks of a big door (no item). */
    public static final DeferredBlock<DoorPartBlock> DOOR_PART = REGISTER.registerBlock("door_part", DoorPartBlock::new,
        () -> BlockBehaviour.Properties.of().strength(3.0F).noOcclusion().dynamicShape().noLootTable().pushReaction(PushReaction.IMMOVEABLE));

    // Carriage and medieval doors: their frame is the block they were crafted with (1.12.2: hand or factory only, no redstone)
    public static final DeferredBlock<BigDoorBlock> CARRIAGE_DOOR = carriage("carriage_door");
    public static final DeferredBlock<BigDoorBlock> MEDIEVAL_DOOR = carriage("medieval_door");

    static {
        for (String wood : List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak")) {
            door3x3(wood, wood, false);
        }
        door3x3("iron", null, false);
        door3x3("rusty", null, false);
    }

    /** The large double doors: the vanilla door of their wood, stretched to 3x3. */
    public static final DeferredBlock<BigDoorBlock> BIG_DOOR_VANILLA = door3x3("vanilla", "oak", true);

    // 1.12.2: hitechdoor (ModelDoor), opened by hand or redstone
    public static final DeferredBlock<BigDoorBlock> HITECH_DOOR = animated("hitech_door", 4.0F, Material.IRON, properties -> new BigDoorBlock(
        BigDoorBlock.Size.HITECH, new DoorDescriptor().setMovement(DoorMovements.HITECH_DOOR).setSound(DoorSounds.PNEUMATIC_DOOR)
            .setOpeningTime(HitechDoorMovement.OPENING_TIME).setDoubleDoor(false),
        IDoorBlock.DoorModel.OBJ, "hitech_door", "hitech_door", null, false, properties), false);

    // 1.12.2: rustyHatch (hand only, explosion proof)
    public static final DeferredBlock<RustyHatchBlock> RUSTY_HATCH = animated("rusty_hatch", 3.0F, Material.IRON,
        properties -> new RustyHatchBlock(new DoorDescriptor().setMovement(DoorMovements.RUSTY_HATCH).setSound(DoorSounds.RUSTY_HATCH)
            .setOpeningTime(60).setDoubleDoor(false), properties.explosionResistance(10000)), false);

    // 1.12.2: rustyLadder, a ladder of iron rungs
    public static final DeferredBlock<LadderBlock> RUSTY_LADDER = REGISTER.registerBlock("rusty_ladder", LadderBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(BlockSoundSets.LADDER).noOcclusion().requiresCorrectToolForDrops()
            .pushReaction(PushReaction.POPPED));

    static {
        MDItems.REGISTER.registerItem("rusty_ladder", properties -> new BlockItem(RUSTY_LADDER.get(), properties),
            () -> new Item.Properties().useBlockDescriptionPrefix());
    }

    /** A garage door panel: redstone opens its column and the columns beside it. */
    public static final DeferredBlock<GarageDoorBlock> GARAGE_DOOR = animated("garage_door", 2.0F, Material.WOOD,
        properties -> new GarageDoorBlock(new DoorDescriptor().setMovement(DoorMovements.GARAGE_DOOR).setSound(DoorSounds.SILENT_DOOR)
            .setDoubleDoor(false).setRedstoneBehavior(RedstoneBehavior.REDSTONE_ONLY), properties), false);

    // 1.12.2: forcefieldDoor, made with the forcefield controller (no item); it can't be broken, only taken down with the controller
    public static final DeferredBlock<ForcefieldBlock> FORCEFIELD = REGISTER.registerBlock("forcefield", ForcefieldBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0F, 3600000.0F).sound(BlockSoundSets.ANVIL)
            .noOcclusion().noLootTable().emissiveRendering(state -> true).pushReaction(PushReaction.IMMOVEABLE)
            .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos, box) -> false));

    // 1.12.2: customDoor, made in the door factory (its item comes from there)
    public static final DeferredBlock<CustomDoorBlock> CUSTOM_DOOR = animated("custom_door", 2.0F, Material.WOOD,
        properties -> new CustomDoorBlock(setType(Material.WOOD), new DoorDescriptor(), properties), true);

    public static final DeferredBlock<DoorFactoryBlock> DOOR_FACTORY = REGISTER.registerBlock("door_factory", DoorFactoryBlock::new,
        () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5F).sound(BlockSoundSets.METAL).requiresCorrectToolForDrops());

    static {
        MDItems.REGISTER.registerItem("door_factory", properties -> new BlockItem(DOOR_FACTORY.get(), properties),
            () -> new Item.Properties().useBlockDescriptionPrefix());
    }

    private MDBlocks() {}

    private static DeferredBlock<BigDoorBlock> carriage(String name) {
        return animated(name, 5.0F, Material.WOOD, properties -> new BigDoorBlock(BigDoorBlock.Size.CARRIAGE,
            new DoorDescriptor().setMovement(DoorMovements.CARRIAGE_DOOR).setSound(DoorSounds.CARRIAGE_DOOR).setOpeningTime(20)
                .setDoubleDoor(false).setRedstoneBehavior(RedstoneBehavior.HAND_ONLY),
            IDoorBlock.DoorModel.OBJ, name, "big_door", null, false, properties.sound(BlockSoundSets.STONE).explosionResistance(10.0F)), false);
    }

    /**
     * Registers a 3x3 door, big_door_[type]_3x3.
     *
     * @param wood its wood, null for metal doors
     */
    private static DeferredBlock<BigDoorBlock> door3x3(String type, @Nullable String wood, boolean vanilla) {
        String name = "big_door_" + type + "_3x3";
        boolean metal = wood == null;
        return animated(name, metal ? 5.0F : 3.0F, metal ? Material.IRON : Material.WOOD, properties -> new BigDoorBlock(BigDoorBlock.Size.DOOR_3X3,
            new DoorDescriptor().setMovement(DoorMovements.DOOR_3X3).setSound(metal ? DoorSounds.RUSTY_DOOR : DoorSounds.VANILLA_DOOR)
                .setOpeningTime(15).setDoubleDoor(false),
            IDoorBlock.DoorModel.BIG_3X3, name, null, wood, vanilla, metal ? properties.explosionResistance(200) : properties), false);
    }

    public static List<DeferredBlock<? extends Block>> animatedBlocks() {
        return Collections.unmodifiableList(ANIMATED);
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
        WOOD(BlockSoundSets.WOOD, MapColor.WOOD, true),
        IRON(BlockSoundSets.METAL, MapColor.METAL, false),
        PAPER(BlockSoundSets.WOOL, MapColor.WOOL, true),
        CLOTH(BlockSoundSets.WOOL, MapColor.WOOL, false);

        final ResourceKey<BlockSoundSet> soundType;
        final MapColor mapColor;
        final boolean openedByMobs;

        Material(ResourceKey<BlockSoundSet> soundType, MapColor mapColor, boolean openedByMobs) {
            this.soundType = soundType;
            this.mapColor = mapColor;
            this.openedByMobs = openedByMobs;
        }

        boolean isMetal() {
            return this == IRON;
        }
    }

    /**
     * Registers a door drawn with door panels.
     */
    private static DeferredBlock<MalisisDoorBlock> door(String name, String texture, float hardness, Material material, Supplier<DoorDescriptor> descriptor) {
        return animated(name, hardness, material, properties -> new MalisisDoorBlock(setType(material), descriptor.get(), texture, null, properties), true);
    }

    /**
     * Registers an animated block and its item (both with the block's name, like 1.12.2).
     *
     * @param twoHigh whether it is two blocks high (a door), placed with a double-high item
     */
    private static <B extends Block> DeferredBlock<B> animated(String name, float hardness, Material material, Function<BlockBehaviour.Properties, B> factory,
                                                               boolean twoHigh) {
        DeferredBlock<B> block = REGISTER.registerBlock(name, factory, () -> properties(hardness, material));
        MDItems.REGISTER.registerItem(name, properties -> twoHigh ? new DoubleHighBlockItem(block.get(), properties) : new BlockItem(block.get(), properties),
            () -> new Item.Properties().useBlockDescriptionPrefix());
        ANIMATED.add(block);
        return block;
    }

    /**
     * The block set type of a door: its material's sounds (the door's own come from its descriptor) and whether villagers and wind
     * charges open it.
     */
    private static BlockSetType setType(Material material) {
        return new BlockSetType(material.openedByMobs, material.openedByMobs, false,
            BlockSetType.PressurePlateSensitivity.EVERYTHING, material.soundType,
            material.isMetal() ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.WOODEN_DOOR_CLOSE,
            material.isMetal() ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.WOODEN_DOOR_OPEN,
            material.isMetal() ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
            material.isMetal() ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_OPEN,
            SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_OFF, SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundEvents.WOODEN_BUTTON_CLICK_ON);
    }

    private static BlockBehaviour.Properties properties(float hardness, Material material) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
            .mapColor(material.mapColor)
            .strength(hardness)
            .sound(material.soundType)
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
