package net.malisis.doors.registry;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.factory.DoorFactoryBlockEntity;
import net.malisis.doors.vanilla.VanillaDoors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MDBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MalisisDoors.MOD_ID);

    /**
     * Every animated door, trapdoor and fence gate (1.12.2: DoorTileEntity and its subclasses). Blocks register first, so they are all known here.
     */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DoorBlockEntity>> DOOR = REGISTER.register("door",
        () -> new BlockEntityType<>(DoorBlockEntity::new, doorBlocks()));

    /** The door factory's slots and settings (1.12.2: DoorFactoryTileEntity). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DoorFactoryBlockEntity>> DOOR_FACTORY = REGISTER.register("door_factory",
        () -> new BlockEntityType<>(DoorFactoryBlockEntity::new, Set.of(MDBlocks.DOOR_FACTORY.get())));

    private MDBlockEntities() {}

    /**
     * The mod's animated blocks and the vanilla doors, trapdoors and fence gates it animates.
     */
    private static Set<Block> doorBlocks() {
        return Stream.concat(MDBlocks.animatedBlocks().stream().map(DeferredHolder::get),
            BuiltInRegistries.BLOCK.stream().filter(VanillaDoors::isAnimated)).collect(Collectors.toUnmodifiableSet());
    }
}
