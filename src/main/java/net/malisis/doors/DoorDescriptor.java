package net.malisis.doors;

import java.util.Objects;

import javax.annotation.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import net.malisis.doors.movement.DoorMovements;
import net.malisis.doors.movement.IDoorMovement;
import net.malisis.doors.sound.DoorSounds;
import net.malisis.doors.sound.IDoorSound;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * How a door behaves: its movement, sound, timings, redstone behavior, double door and proximity detection, and its digicode.
 * <p>
 * Each door block has a default one; a door's block entity keeps its own copy, which the door factory can change. Saved with the
 * 1.12.2 keys, so converted doors keep their settings. Movements and sounds are saved by id, also when this version doesn't have them
 * yet: the door then moves with the default movement but keeps its id.
 */
public class DoorDescriptor {
    public enum RedstoneBehavior {
        STANDARD,
        REDSTONE_ONLY,
        REDSTONE_LOCK,
        HAND_ONLY;

        public static RedstoneBehavior byOrdinal(int ordinal) {
            RedstoneBehavior[] values = values();
            return ordinal >= 0 && ordinal < values.length ? values[ordinal] : STANDARD;
        }
    }

    /**
     * A door item's settings, as the door factory set them (1.12.2: the descriptor in the item NBT).
     */
    public static final Codec<DoorDescriptor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("movement").forGetter(DoorDescriptor::getMovementId),
            Codec.STRING.fieldOf("sound").forGetter(DoorDescriptor::getSoundId),
            Codec.INT.fieldOf("opening_time").forGetter(DoorDescriptor::getOpeningTime),
            Codec.INT.optionalFieldOf("auto_close_time", 0).forGetter(DoorDescriptor::getAutoCloseTime),
            Codec.INT.optionalFieldOf("redstone_behavior", 0).forGetter(descriptor -> descriptor.getRedstoneBehavior().ordinal()),
            Codec.BOOL.optionalFieldOf("double_door", true).forGetter(DoorDescriptor::isDoubleDoor),
            Codec.BOOL.optionalFieldOf("proximity_detection", false).forGetter(DoorDescriptor::hasProximityDetection),
            Codec.STRING.optionalFieldOf("code", "").forGetter(descriptor -> descriptor.code == null ? "" : descriptor.code))
        .apply(instance, DoorDescriptor::of));
    public static final StreamCodec<ByteBuf, DoorDescriptor> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC, NbtAccounter::defaultQuota);

    private String movementId = DoorMovements.ROTATING_DOOR;
    private String soundId = DoorSounds.VANILLA_DOOR;
    private int openingTime = 6;
    private int autoCloseTime = 0;
    private RedstoneBehavior redstoneBehavior = RedstoneBehavior.STANDARD;
    private boolean doubleDoor = true;
    private boolean proximityDetection = false;
    @Nullable
    private String code;

    private static DoorDescriptor of(String movement, String sound, int openingTime, int autoCloseTime, int redstone, boolean doubleDoor,
                                     boolean proximity, String code) {
        return new DoorDescriptor().setMovement(movement).setSound(sound).setOpeningTime(openingTime).setAutoCloseTime(autoCloseTime)
            .setRedstoneBehavior(RedstoneBehavior.byOrdinal(redstone)).setDoubleDoor(doubleDoor).setProximityDetection(proximity).setCode(code);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DoorDescriptor descriptor
            && movementId.equals(descriptor.movementId)
            && soundId.equals(descriptor.soundId)
            && openingTime == descriptor.openingTime
            && autoCloseTime == descriptor.autoCloseTime
            && redstoneBehavior == descriptor.redstoneBehavior
            && doubleDoor == descriptor.doubleDoor
            && proximityDetection == descriptor.proximityDetection
            && Objects.equals(code, descriptor.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(movementId, soundId, openingTime, autoCloseTime, redstoneBehavior, doubleDoor, proximityDetection, code);
    }

    public DoorDescriptor copy() {
        DoorDescriptor copy = new DoorDescriptor();
        copy.movementId = movementId;
        copy.soundId = soundId;
        copy.openingTime = openingTime;
        copy.autoCloseTime = autoCloseTime;
        copy.redstoneBehavior = redstoneBehavior;
        copy.doubleDoor = doubleDoor;
        copy.proximityDetection = proximityDetection;
        copy.code = code;
        return copy;
    }

    public String getMovementId() {
        return movementId;
    }

    public IDoorMovement getMovement() {
        return DoorMovements.get(movementId);
    }

    public DoorDescriptor setMovement(String movementId) {
        this.movementId = movementId;
        return this;
    }

    public String getSoundId() {
        return soundId;
    }

    @Nullable
    public IDoorSound getSound() {
        return DoorSounds.get(soundId);
    }

    public DoorDescriptor setSound(String soundId) {
        this.soundId = soundId;
        return this;
    }

    public int getOpeningTime() {
        return openingTime;
    }

    public DoorDescriptor setOpeningTime(int openingTime) {
        this.openingTime = openingTime;
        return this;
    }

    public int getAutoCloseTime() {
        return autoCloseTime;
    }

    public DoorDescriptor setAutoCloseTime(int autoCloseTime) {
        this.autoCloseTime = autoCloseTime;
        return this;
    }

    public RedstoneBehavior getRedstoneBehavior() {
        return redstoneBehavior;
    }

    public DoorDescriptor setRedstoneBehavior(RedstoneBehavior redstoneBehavior) {
        this.redstoneBehavior = redstoneBehavior;
        return this;
    }

    public boolean isDoubleDoor() {
        return doubleDoor;
    }

    public DoorDescriptor setDoubleDoor(boolean doubleDoor) {
        this.doubleDoor = doubleDoor;
        return this;
    }

    public boolean hasProximityDetection() {
        return proximityDetection;
    }

    public DoorDescriptor setProximityDetection(boolean proximityDetection) {
        this.proximityDetection = proximityDetection;
        return this;
    }

    @Nullable
    public String getCode() {
        return code;
    }

    public DoorDescriptor setCode(@Nullable String code) {
        this.code = code == null || code.isEmpty() ? null : code;
        return this;
    }

    public boolean hasCode() {
        return code != null;
    }

    /**
     * Reads the settings saved with the 1.12.2 keys; missing ones keep their current value.
     */
    public void read(ValueInput input) {
        input.getString("movement").ifPresent(id -> movementId = id);
        input.getString("sound").ifPresent(id -> soundId = id);
        input.getInt("openingTime").ifPresent(time -> openingTime = time);
        input.getInt("autoCloseTime").ifPresent(time -> autoCloseTime = time);
        // 1.12.2 before redstoneBehavior: a redstone-only flag
        if (input.getBooleanOr("redstone", false)) {
            redstoneBehavior = RedstoneBehavior.REDSTONE_ONLY;
        }
        input.getInt("redstoneBehavior").ifPresent(ordinal -> redstoneBehavior = RedstoneBehavior.byOrdinal(ordinal));
        doubleDoor = input.getBooleanOr("doubleDoor", doubleDoor);
        proximityDetection = input.getBooleanOr("proximityDetection", proximityDetection);
        setCode(input.getStringOr("code", code == null ? "" : code));
    }

    public void write(ValueOutput output) {
        output.putString("movement", movementId);
        output.putString("sound", soundId);
        output.putInt("openingTime", openingTime);
        output.putInt("autoCloseTime", autoCloseTime);
        output.putInt("redstoneBehavior", redstoneBehavior.ordinal());
        output.putBoolean("doubleDoor", doubleDoor);
        output.putBoolean("proximityDetection", proximityDetection);
        if (code != null) {
            output.putString("code", code);
        }
    }
}
