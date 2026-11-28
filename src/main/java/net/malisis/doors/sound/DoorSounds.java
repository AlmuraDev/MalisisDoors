package net.malisis.doors.sound;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.malisis.doors.DoorState;
import net.malisis.doors.MalisisDoors;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's sound events, and the door sounds by id (1.12.2: DoorRegistry). The ids are the 1.12.2 ones, which doors and door items
 * save. Sounds are added as their doors are ported.
 */
public final class DoorSounds {
    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, MalisisDoors.MOD_ID);

    public static final String SILENT_DOOR = "silent_door";
    public static final String VANILLA_DOOR = "vanilla_door";
    public static final String IRON_DOOR = "iron_door";
    public static final String GLASS_DOOR = "glass_door";
    public static final String JAIL_DOOR = "jail_door";
    public static final String PNEUMATIC_DOOR = "pneumatic_door";
    public static final String SHOJI_DOOR = "shoji_door";
    public static final String FENCE_GATE = "fence_gate";
    public static final String RUSTY_HATCH = "rusty_hatch";
    public static final String CARRIAGE_DOOR = "carriage_door";
    public static final String RUSTY_DOOR = "rustyDoor";
    public static final String WOODEN_TRAPDOOR = "wooden_trapdoor";
    public static final String IRON_TRAPDOOR = "iron_trapdoor";

    // The sound event names of 1.12.2's sounds.json
    private static final Supplier<SoundEvent> SLIDING_DOOR_SOUND = sound("slidingdooro");
    private static final Supplier<SoundEvent> JAIL_DOOR_SOUND = sound("jaildoor");
    private static final Supplier<SoundEvent> SPACE_DOOR_OPEN = sound("space_door_open");
    private static final Supplier<SoundEvent> SPACE_DOOR_CLOSE = sound("space_door_close");
    private static final Supplier<SoundEvent> SHOJI_DOOR_SOUND = sound("shoji_door");
    private static final Supplier<SoundEvent> RUSTY_HATCH_OPEN = sound("rustyhatch_open");
    private static final Supplier<SoundEvent> RUSTY_HATCH_CLOSE = sound("rustyhatch_close");
    private static final Supplier<SoundEvent> CARRIAGE_OPENING = sound("carriage_opening");
    private static final Supplier<SoundEvent> CARRIAGE_CLOSING = sound("carriage_closing");
    private static final Supplier<SoundEvent> CARRIAGE_CLOSED = sound("carriage_closed");
    private static final Supplier<SoundEvent> RUSTY_DOOR_OPENING = sound("rustydoor_opening");
    private static final Supplier<SoundEvent> RUSTY_DOOR_CLOSING = sound("rustydoor_closing");
    private static final Supplier<SoundEvent> RUSTY_DOOR_CLOSED = sound("rustydoor_closed");

    private static final Map<String, IDoorSound> SOUNDS = new LinkedHashMap<>();

    static {
        SOUNDS.put(SILENT_DOOR, state -> null);
        SOUNDS.put(VANILLA_DOOR, state -> openedOrClosed(state, SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.WOODEN_DOOR_CLOSE));
        SOUNDS.put(IRON_DOOR, state -> openedOrClosed(state, SoundEvents.IRON_DOOR_OPEN, SoundEvents.IRON_DOOR_CLOSE));
        SOUNDS.put(WOODEN_TRAPDOOR, state -> openedOrClosed(state, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundEvents.WOODEN_TRAPDOOR_CLOSE));
        SOUNDS.put(IRON_TRAPDOOR, state -> openedOrClosed(state, SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE));
        SOUNDS.put(GLASS_DOOR, state -> state.isMoving() ? SLIDING_DOOR_SOUND.get() : null);
        SOUNDS.put(JAIL_DOOR, state -> state.isMoving() ? JAIL_DOOR_SOUND.get() : null);
        SOUNDS.put(PNEUMATIC_DOOR, state -> state == DoorState.OPENING ? SPACE_DOOR_OPEN.get() : state == DoorState.CLOSING ? SPACE_DOOR_CLOSE.get() : null);
        SOUNDS.put(SHOJI_DOOR, state -> state.isMoving() ? SHOJI_DOOR_SOUND.get() : null);
        SOUNDS.put(FENCE_GATE, state -> openedOrClosed(state, SoundEvents.FENCE_GATE_OPEN, SoundEvents.FENCE_GATE_CLOSE));
        SOUNDS.put(RUSTY_HATCH, state -> state == DoorState.OPENING ? RUSTY_HATCH_OPEN.get() : state == DoorState.CLOSING ? RUSTY_HATCH_CLOSE.get() : null);
        SOUNDS.put(CARRIAGE_DOOR, state -> threeSounds(state, CARRIAGE_OPENING, CARRIAGE_CLOSING, CARRIAGE_CLOSED));
        SOUNDS.put(RUSTY_DOOR, state -> threeSounds(state, RUSTY_DOOR_OPENING, RUSTY_DOOR_CLOSING, RUSTY_DOOR_CLOSED));
    }

    private DoorSounds() {}

    private static Supplier<SoundEvent> sound(String name) {
        return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(MalisisDoors.id(name)));
    }

    /**
     * Vanilla doors' sounds: when they start opening and when they are shut.
     */
    @Nullable
    private static SoundEvent openedOrClosed(DoorState state, SoundEvent open, SoundEvent close) {
        return state == DoorState.OPENING ? open : state == DoorState.CLOSED ? close : null;
    }

    /**
     * Big doors' sounds: opening, closing, and shut.
     */
    @Nullable
    private static SoundEvent threeSounds(DoorState state, Supplier<SoundEvent> opening, Supplier<SoundEvent> closing, Supplier<SoundEvent> closed) {
        return switch (state) {
            case OPENING -> opening.get();
            case CLOSING -> closing.get();
            case CLOSED -> closed.get();
            default -> null;
        };
    }

    /**
     * Gets a door sound by id, or null if it doesn't exist (yet).
     */
    @Nullable
    public static IDoorSound get(String id) {
        return SOUNDS.get(id);
    }

    public static Set<String> ids() {
        return SOUNDS.keySet();
    }
}
