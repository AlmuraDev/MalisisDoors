package net.malisis.doors.movement;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The movements by id (1.12.2: DoorRegistry). The ids are the 1.12.2 ones, which doors and door items save.
 * <p>
 * Movements are added as they are ported; a door with a movement this version doesn't have yet moves like a rotating door.
 */
public final class DoorMovements {
    public static final String ROTATING_DOOR = "rotating_door";
    public static final String SLIDING_DOOR = "sliding_door";
    public static final String SLIDING_UP_DOOR = "sliding_up_door";
    public static final String SLIDING_SPLIT_DOOR = "sliding_split_door";
    public static final String CURTAIN = "curtain";
    public static final String SLIDING_TRAPDOOR = "sliding_trapdoor";
    public static final String FENCE_GATE = "fence_gate";
    public static final String SALOON_DOOR = "saloon_door";
    public static final String VERTICAL_HATCH = "vertical_hatch";
    public static final String CARRIAGE_DOOR = "carriageDoor";
    public static final String DOOR_3X3 = "door3x3";
    public static final String RUSTY_HATCH = "rusty_hatch";
    public static final String GARAGE_DOOR = "garage_door";
    public static final String ROTATING_SPLIT_DOOR = "rotating_split_door";
    public static final String VAULT_DOOR = "vault_door";
    public static final String SLIDING_4WAYS = "sliding_4ways";
    public static final String ROTATING_4WAYS = "rotating_4ways";
    public static final String ROTATE_AROUND = "rotate_around";
    public static final String ROTATE_SLIDE = "rotate_slide";
    public static final String ROTATE_PLACE = "rotate_place";
    public static final String VANISHING_DOOR = "vanishing_door";
    public static final String SPINNING_DOOR = "spinning_door";
    public static final String SPINNING_AROUND_DOOR = "spinning_around_door";
    public static final String DOUBLE_SLIDE_LEFT = "double_slide_left";
    public static final String DOUBLE_SLIDE_RIGHT = "double_slide_right";
    public static final String DOUBLE_ROTATE_LEFT = "double_rotate_left";
    public static final String DOUBLE_ROTATE_RIGHT = "double_rotate_right";
    public static final String HITECH_DOOR = "hitech_door";
    public static final String TRAP_DOOR = "trap_door";

    private static final Map<String, IDoorMovement> MOVEMENTS = new LinkedHashMap<>();
    private static final IDoorMovement DEFAULT;

    static {
        DEFAULT = register(ROTATING_DOOR, new RotatingDoorMovement());
        register(SLIDING_DOOR, new SlidingDoorMovement());
        register(SLIDING_UP_DOOR, new SlidingUpDoorMovement());
        register(SLIDING_SPLIT_DOOR, new SlidingSplitDoorMovement());
        register(CURTAIN, new CurtainMovement());
        register(SLIDING_TRAPDOOR, new SlidingTrapDoorMovement());
        register(FENCE_GATE, new FenceGateMovement());
        register(SALOON_DOOR, new SaloonDoorMovement());
        register(VERTICAL_HATCH, new VerticalHatchMovement());
        register(CARRIAGE_DOOR, BigDoorMovement.carriage());
        register(DOOR_3X3, BigDoorMovement.door3x3());
        register(RUSTY_HATCH, new RustyHatchMovement());
        register(GARAGE_DOOR, new GarageDoorMovement());
        register(ROTATING_SPLIT_DOOR, new RotatingSplitDoorMovement());
        register(VAULT_DOOR, new VaultDoorMovement());
        register(SLIDING_4WAYS, new Sliding4WaysMovement());
        register(ROTATING_4WAYS, new Rotating4WaysMovement());
        register(ROTATE_AROUND, new RotateAroundMovement());
        register(ROTATE_SLIDE, new RotateAndSlideMovement());
        register(ROTATE_PLACE, new RotateAndPlaceMovement());
        register(VANISHING_DOOR, new VanishingDoorMovement());
        register(SPINNING_DOOR, new SpinningDoorMovement());
        register(SPINNING_AROUND_DOOR, new SpinningAroundDoorMovement());
        register(DOUBLE_SLIDE_LEFT, new DoubleSlideMovement(false));
        register(DOUBLE_SLIDE_RIGHT, new DoubleSlideMovement(true));
        register(DOUBLE_ROTATE_LEFT, new DoubleRotateMovement(false));
        register(DOUBLE_ROTATE_RIGHT, new DoubleRotateMovement(true));
        register(HITECH_DOOR, new HitechDoorMovement());
        register(TRAP_DOOR, new TrapDoorMovement());
    }

    private DoorMovements() {}

    private static IDoorMovement register(String id, IDoorMovement movement) {
        MOVEMENTS.put(id, movement);
        return movement;
    }

    /**
     * Gets a movement by id, or the rotating door's if it doesn't exist (yet).
     */
    public static IDoorMovement get(String id) {
        return MOVEMENTS.getOrDefault(id, DEFAULT);
    }

    public static Set<String> ids() {
        return MOVEMENTS.keySet();
    }

    /**
     * The movements of a two-block door, the only doors the door factory gives another movement (1.12.2 left out its "special" ones).
     * The others move their own block's shape and parts: trapdoors, gates, the saloon door and reinforced door, big doors, hatches.
     */
    private static final Set<String> DOOR_MOVEMENTS = Set.of(ROTATING_DOOR, SLIDING_DOOR, SLIDING_UP_DOOR, SLIDING_SPLIT_DOOR, CURTAIN,
        ROTATING_SPLIT_DOOR, VAULT_DOOR, SLIDING_4WAYS, ROTATING_4WAYS, ROTATE_AROUND, ROTATE_SLIDE, ROTATE_PLACE, VANISHING_DOOR,
        SPINNING_DOOR, SPINNING_AROUND_DOOR, DOUBLE_SLIDE_LEFT, DOUBLE_SLIDE_RIGHT, DOUBLE_ROTATE_LEFT, DOUBLE_ROTATE_RIGHT);

    /**
     * Whether a two-block door can be given a movement.
     */
    public static boolean isDoorMovement(String id) {
        return DOOR_MOVEMENTS.contains(id);
    }

    /**
     * Whether a block whose own movement is the first can move with the second: its own, or another door movement for a door that
     * moves as a door.
     */
    public static boolean fits(String own, String movement) {
        return movement.equals(own) || isDoorMovement(own) && isDoorMovement(movement);
    }

    /**
     * The movements a two-block door can be given, in their usual order.
     */
    public static List<String> doorMovementIds() {
        return MOVEMENTS.keySet().stream().filter(DOOR_MOVEMENTS::contains).toList();
    }
}
