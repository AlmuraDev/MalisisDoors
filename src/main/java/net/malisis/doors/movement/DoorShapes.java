package net.malisis.doors.movement;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.blockentity.DoorBlockEntity;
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
     * Gets where a closed half ends up once open: its closed box moved by its part's animations played to the end. A half moved out
     * of its block has none.
     */
    @Nullable
    public static AABB moved(IDoorMovement movement, DoorBlockEntity door, boolean top) {
        AABB closed = movement.getClosedBox(door, top);
        if (closed == null) {
            return null;
        }
        // The animations work on the whole door, the top half one block up
        float lift = top ? 1 : 0;
        Matrix4f matrix = new Matrix4f();
        String part = top ? DoorParts.TOP : DoorParts.BOTTOM;
        for (PartAnimation animation : movement.getAnimations(door)) {
            if (animation.appliesTo(part)) {
                animation.transform().apply(matrix, 1);
            }
        }
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        Vector3f corner = new Vector3f();
        for (int i = 0; i < 8; i++) {
            matrix.transformPosition((float) ((i & 1) == 0 ? closed.minX : closed.maxX), (float) ((i & 2) == 0 ? closed.minY : closed.maxY) + lift,
                (float) ((i & 4) == 0 ? closed.minZ : closed.maxZ), corner);
            minX = Math.min(minX, corner.x);
            minY = Math.min(minY, corner.y);
            minZ = Math.min(minZ, corner.z);
            maxX = Math.max(maxX, corner.x);
            maxY = Math.max(maxY, corner.y);
            maxZ = Math.max(maxZ, corner.z);
        }
        AABB box = new AABB(snap(minX), snap(minY - lift), snap(minZ), snap(maxX), snap(maxY - lift), snap(maxZ));
        return box.intersects(UNIT) ? box : null;
    }

    /**
     * Drops the float error of quarter turns, so a box on a block edge stays on it.
     */
    private static double snap(double value) {
        return Math.round(value * 10000) / 10000D;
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
