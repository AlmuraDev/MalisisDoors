package net.malisis.doors.factory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.malisis.doors.DoorDescriptor;
import net.malisis.doors.DoorDescriptor.RedstoneBehavior;
import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.sound.DoorSounds;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What the door factory is set to (1.12.2: DoorFactoryTileEntity's fields): make a custom door or modify doors, and the settings to
 * give them.
 *
 * @param create make a custom door, else modify the doors in the edit slot
 * @param movement the movement id; empty keeps a modified door's own
 * @param sound the sound id; empty keeps a modified door's own
 * @param code the digicode, empty for none
 * @param wood the wood of a modified wooden 3x3 door, empty to match the blocks around it
 */
public record FactorySettings(boolean create, String movement, String sound, int openingTime, int autoCloseTime, RedstoneBehavior redstone,
                              boolean doubleDoor, boolean proximity, String code, String wood) {
    public static final FactorySettings DEFAULT = new FactorySettings(true, DoorMovements.ROTATING_DOOR, DoorSounds.VANILLA_DOOR, 6, 0,
        RedstoneBehavior.STANDARD, true, false, "", "");

    public static final Codec<FactorySettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("create").forGetter(FactorySettings::create),
            Codec.STRING.fieldOf("movement").forGetter(FactorySettings::movement),
            Codec.STRING.fieldOf("sound").forGetter(FactorySettings::sound),
            Codec.INT.fieldOf("opening_time").forGetter(FactorySettings::openingTime),
            Codec.INT.fieldOf("auto_close_time").forGetter(FactorySettings::autoCloseTime),
            Codec.INT.xmap(RedstoneBehavior::byOrdinal, RedstoneBehavior::ordinal).fieldOf("redstone").forGetter(FactorySettings::redstone),
            Codec.BOOL.fieldOf("double_door").forGetter(FactorySettings::doubleDoor),
            Codec.BOOL.fieldOf("proximity").forGetter(FactorySettings::proximity),
            Codec.STRING.fieldOf("code").forGetter(FactorySettings::code),
            Codec.STRING.fieldOf("wood").forGetter(FactorySettings::wood))
        .apply(instance, FactorySettings::new));
    public static final StreamCodec<ByteBuf, FactorySettings> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC, NbtAccounter::defaultQuota);

    /**
     * Gets the settings for a door: these, keeping the door's own movement or sound where they are left empty.
     *
     * @param own the door's current settings
     * @param movable whether the door can take another movement (big doors and gates have their own)
     */
    public DoorDescriptor apply(DoorDescriptor own, boolean movable) {
        DoorDescriptor descriptor = own.copy()
            .setOpeningTime(openingTime)
            .setAutoCloseTime(Math.max(0, autoCloseTime))
            .setRedstoneBehavior(redstone)
            .setProximityDetection(proximity)
            .setCode(code);
        if (!sound.isEmpty()) {
            descriptor.setSound(sound);
        }
        if (movable) {
            descriptor.setDoubleDoor(doubleDoor);
            // Only a door's movements: the others need their own block's shape and parts
            if (DoorMovements.isDoorMovement(movement)) {
                descriptor.setMovement(movement);
            }
        }
        return descriptor;
    }
}
