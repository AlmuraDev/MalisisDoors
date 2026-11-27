package net.malisis.doors;

/**
 * Where a door is in its movement. Saved by ordinal, like 1.12.2.
 */
public enum DoorState {
    CLOSED, CLOSING, OPENED, OPENING;

    public boolean isMoving() {
        return this == CLOSING || this == OPENING;
    }

    /**
     * Whether the door is open or opening (moving towards open).
     */
    public boolean isOpenOrOpening() {
        return this == OPENED || this == OPENING;
    }

    public static DoorState byOrdinal(int ordinal) {
        DoorState[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : CLOSED;
    }
}
