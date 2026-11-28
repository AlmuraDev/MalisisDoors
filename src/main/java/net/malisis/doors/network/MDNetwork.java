package net.malisis.doors.network;

import io.netty.buffer.ByteBuf;
import net.malisis.doors.MalisisDoors;
import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.factory.DoorFactoryBlockEntity;
import net.malisis.doors.factory.DoorFactoryMenu;
import net.malisis.doors.factory.FactorySettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The mod's messages (1.12.2: DoorFactoryMessage and DigicodeMessage). The client handles {@link OpenDigicode} itself (see the client
 * package), so nothing here refers to client classes.
 */
public final class MDNetwork {
    /** How far a player may be from what they change, squared. */
    private static final double REACH_SQUARED = 64;

    private MDNetwork() {}

    /**
     * The door factory's new settings, from its screen.
     */
    public record FactorySettingsChanged(BlockPos pos, FactorySettings settings) implements CustomPacketPayload {
        public static final Type<FactorySettingsChanged> TYPE = new Type<>(MalisisDoors.id("factory_settings"));
        public static final StreamCodec<ByteBuf, FactorySettingsChanged> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FactorySettingsChanged::pos, FactorySettings.STREAM_CODEC, FactorySettingsChanged::settings, FactorySettingsChanged::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * The door factory's create or modify button.
     */
    public record CreateDoor(BlockPos pos) implements CustomPacketPayload {
        public static final Type<CreateDoor> TYPE = new Type<>(MalisisDoors.id("create_door"));
        public static final StreamCodec<ByteBuf, CreateDoor> STREAM_CODEC = BlockPos.STREAM_CODEC.map(CreateDoor::new, CreateDoor::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Shows a door's digicode to the player who clicked it.
     */
    public record OpenDigicode(BlockPos pos) implements CustomPacketPayload {
        public static final Type<OpenDigicode> TYPE = new Type<>(MalisisDoors.id("open_digicode"));
        public static final StreamCodec<ByteBuf, OpenDigicode> STREAM_CODEC = BlockPos.STREAM_CODEC.map(OpenDigicode::new, OpenDigicode::pos);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * The code typed on a door's digicode; the server checks it.
     */
    public record EnterCode(BlockPos pos, String code) implements CustomPacketPayload {
        public static final Type<EnterCode> TYPE = new Type<>(MalisisDoors.id("enter_code"));
        public static final StreamCodec<ByteBuf, EnterCode> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, EnterCode::pos, ByteBufCodecs.stringUtf8(16), EnterCode::code, EnterCode::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(FactorySettingsChanged.TYPE, FactorySettingsChanged.STREAM_CODEC, MDNetwork::onFactorySettings);
        registrar.playToServer(CreateDoor.TYPE, CreateDoor.STREAM_CODEC, MDNetwork::onCreateDoor);
        registrar.playToServer(EnterCode.TYPE, EnterCode.STREAM_CODEC, MDNetwork::onEnterCode);
        // Handled by the client (MalisisDoorsClient)
        registrar.playToClient(OpenDigicode.TYPE, OpenDigicode.STREAM_CODEC);
    }

    /**
     * Gets the factory a player has open, if it is the one the message is about.
     */
    private static DoorFactoryBlockEntity getOpenFactory(Player player, BlockPos pos) {
        if (player.containerMenu instanceof DoorFactoryMenu menu && menu.getPos().equals(pos)
            && player.level().getBlockEntity(pos) instanceof DoorFactoryBlockEntity factory) {
            return factory;
        }
        return null;
    }

    private static void onFactorySettings(FactorySettingsChanged message, IPayloadContext context) {
        DoorFactoryBlockEntity factory = getOpenFactory(context.player(), message.pos());
        if (factory != null) {
            factory.setSettings(message.settings());
        }
    }

    private static void onCreateDoor(CreateDoor message, IPayloadContext context) {
        DoorFactoryBlockEntity factory = getOpenFactory(context.player(), message.pos());
        if (factory != null) {
            factory.createDoor();
        }
    }

    /**
     * Opens the door when the code is right (1.12.2 trusted the client's check).
     */
    private static void onEnterCode(EnterCode message, IPayloadContext context) {
        Player player = context.player();
        if (player.distanceToSqr(Vec3.atCenterOf(message.pos())) > REACH_SQUARED) {
            return;
        }
        DoorBlockEntity door = MalisisDoorBlock.getDoor(player.level(), message.pos());
        if (door != null && message.code().equals(door.getDescriptor().getCode()) && !door.isOpened()) {
            door.open();
        }
    }
}
