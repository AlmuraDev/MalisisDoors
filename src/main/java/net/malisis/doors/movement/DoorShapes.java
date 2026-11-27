package net.malisis.doors.movement;

import javax.annotation.Nullable;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Door shapes: from the door's own frame (facing south) to the world.
 */
public final class DoorShapes {
    /** The thickness of a door panel (1.12.2: Door.DOOR_WIDTH). */
    public static final float DOOR_WIDTH = 0.1875F;
    /** One closed door half. */
    public static final AABB HALF = new AABB(0, 0, 0, 1, 1, DOOR_WIDTH);
    /** How far a centered door moves to the middle of the block. */
    public static final float CENTER_OFFSET = 0.5F - DOOR_WIDTH / 2;

    private static final AABB UNIT = new AABB(0, 0, 0, 1, 1, 1);

    private DoorShapes() {}

    /**
     * The angle the door's own frame is turned by around Y, for its facing (south is not turned).
     */
    public static float facingAngle(Direction facing) {
        return switch (facing) {
            case NORTH -> 180;
            case WEST -> -90;
            case EAST -> 90;
            default -> 0;
        };
    }

    /**
     * Gets the world shape of a box of the door's own frame.
     *
     * @param box the box, null for none
     * @param facing the door facing
     * @param centered whether the door is in the middle of the block
     */
    public static VoxelShape toShape(@Nullable AABB box, Direction facing, boolean centered) {
        if (box == null) {
            return Shapes.empty();
        }
        if (centered) {
            box = box.move(0, 0, CENTER_OFFSET);
        }
        box = rotate(box, facing);
        if (!box.intersects(UNIT)) {
            return Shapes.empty();
        }
        box = box.intersect(UNIT);
        return box.getXsize() <= 0 || box.getYsize() <= 0 || box.getZsize() <= 0 ? Shapes.empty() : Shapes.create(box);
    }

    /**
     * Turns a box of the door's own frame to the facing, around the block center (the same turn as the renderer).
     */
    public static AABB rotate(AABB box, Direction facing) {
        double angle = Math.toRadians(facingAngle(facing));
        double cos = Math.round(Math.cos(angle));
        double sin = Math.round(Math.sin(angle));
        double x0 = box.minX - 0.5, z0 = box.minZ - 0.5, x1 = box.maxX - 0.5, z1 = box.maxZ - 0.5;
        // Same as JOML rotateY: x' = x cos + z sin, z' = -x sin + z cos
        double ax = x0 * cos + z0 * sin, az = -x0 * sin + z0 * cos;
        double bx = x1 * cos + z1 * sin, bz = -x1 * sin + z1 * cos;
        return new AABB(Math.min(ax, bx) + 0.5, box.minY, Math.min(az, bz) + 0.5, Math.max(ax, bx) + 0.5, box.maxY, Math.max(az, bz) + 0.5);
    }
}
