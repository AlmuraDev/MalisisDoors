package net.malisis.doors.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;

import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.MalisisDoors;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Data kept on door items (1.12.2 kept it in the item NBT). Big doors copy it to and from their block entity.
 */
public final class MDDataComponents {
    public static final DeferredRegister.DataComponents REGISTER = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MalisisDoors.MOD_ID);

    /**
     * The block a carriage or medieval door's frame is made of (1.12.2: the frame block in the item NBT).
     */
    /**
     * Block states by their network id.
     */
    private static final StreamCodec<ByteBuf, BlockState> BLOCK_STATE_STREAM_CODEC = ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY::byIdOrThrow,
        Block.BLOCK_STATE_REGISTRY::getIdOrThrow);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockState>> FRAME = REGISTER.registerComponentType("frame",
        builder -> builder.persistent(BlockState.CODEC).networkSynchronized(BLOCK_STATE_STREAM_CODEC));

    /**
     * The wood a wooden 3x3 door is shown in (1.12.2: doorWood): oak, spruce, birch, jungle, acacia or dark_oak.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> DOOR_WOOD = REGISTER.registerComponentType("door_wood",
        builder -> builder.persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /**
     * A forcefield controller's energy, 0 to 2000 (1.12.2: energy).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FORCEFIELD_ENERGY = REGISTER.registerComponentType("forcefield_energy",
        builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /**
     * The first corner a forcefield controller picked, and when (1.12.2: start and time).
     */
    public record ForcefieldStart(BlockPos pos, long time) {
        public static final Codec<ForcefieldStart> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(ForcefieldStart::pos),
                Codec.LONG.fieldOf("time").forGetter(ForcefieldStart::time))
            .apply(instance, ForcefieldStart::new));
        public static final StreamCodec<ByteBuf, ForcefieldStart> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ForcefieldStart::pos,
            ByteBufCodecs.VAR_LONG, ForcefieldStart::time,
            ForcefieldStart::new);
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ForcefieldStart>> FORCEFIELD_START = REGISTER.registerComponentType("forcefield_start",
        builder -> builder.persistent(ForcefieldStart.CODEC).networkSynchronized(ForcefieldStart.STREAM_CODEC));

    /**
     * A door item's settings, as the door factory set them (1.12.2: the descriptor in the item NBT).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DoorDescriptor>> DOOR_SETTINGS = REGISTER.registerComponentType("door_settings",
        builder -> builder.persistent(DoorDescriptor.CODEC).networkSynchronized(DoorDescriptor.STREAM_CODEC));

    /**
     * What a custom door is made of (1.12.2: frame, topMaterial and bottomMaterial).
     */
    public record CustomDoorMaterials(BlockState frame, BlockState top, BlockState bottom) {
        public static final Codec<CustomDoorMaterials> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockState.CODEC.fieldOf("frame").forGetter(CustomDoorMaterials::frame),
                BlockState.CODEC.fieldOf("top").forGetter(CustomDoorMaterials::top),
                BlockState.CODEC.fieldOf("bottom").forGetter(CustomDoorMaterials::bottom))
            .apply(instance, CustomDoorMaterials::new));
        public static final StreamCodec<ByteBuf, CustomDoorMaterials> STREAM_CODEC = StreamCodec.composite(
            BLOCK_STATE_STREAM_CODEC, CustomDoorMaterials::frame,
            BLOCK_STATE_STREAM_CODEC, CustomDoorMaterials::top,
            BLOCK_STATE_STREAM_CODEC, CustomDoorMaterials::bottom,
            CustomDoorMaterials::new);
    }

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomDoorMaterials>> CUSTOM_DOOR = REGISTER.registerComponentType("custom_door",
        builder -> builder.persistent(CustomDoorMaterials.CODEC).networkSynchronized(CustomDoorMaterials.STREAM_CODEC));

    private MDDataComponents() {}
}
