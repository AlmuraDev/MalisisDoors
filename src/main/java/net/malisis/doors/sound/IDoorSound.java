package net.malisis.doors.sound;

import javax.annotation.Nullable;

import net.malisis.doors.DoorState;
import net.minecraft.sounds.SoundEvent;

/**
 * The sounds a door plays as its state changes (1.12.2: IDoorSound).
 */
@FunctionalInterface
public interface IDoorSound {
    /**
     * Gets the sound for the state the door just reached, or null for none.
     */
    @Nullable
    SoundEvent getSound(DoorState state);
}
