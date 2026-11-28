package net.malisis.doors.animation;

import org.joml.Matrix4f;

/**
 * One step of a door movement (1.12.2: MalisisCore's Transformation), in the door's own frame: block coordinates, the door facing
 * south. Plain math, so movements can be loaded on the server too.
 */
@FunctionalInterface
public interface Transform {
    /**
     * Applies the transform, as far as the door has opened.
     *
     * @param matrix the matrix to multiply
     * @param progress 0 closed, 1 open
     */
    void apply(Matrix4f matrix, float progress);

    /**
     * This transform, then the next one, both following the same progress.
     */
    default Transform then(Transform next) {
        return (matrix, progress) -> {
            apply(matrix, progress);
            next.apply(matrix, progress);
        };
    }

    /**
     * This transform over a part of the movement only (1.12.2: delay and duration of a chained animation).
     *
     * @param from where it starts, 0 to 1
     * @param to where it ends, 0 to 1
     */
    default Transform during(float from, float to) {
        return (matrix, progress) -> apply(matrix, Math.clamp((progress - from) / (to - from), 0F, 1F));
    }

    /**
     * This transform eased in and out (1.12.2: Transformation.SINUSOIDAL).
     */
    default Transform sinusoidal() {
        return (matrix, progress) -> apply(matrix, (float) (1 - Math.cos(Math.PI * progress)) / 2);
    }

    /**
     * Turns by up to <code>degrees</code> around an axis through a pivot (1.12.2: Rotation with an offset from the block center).
     */
    static Transform rotate(float degrees, float axisX, float axisY, float axisZ, float pivotX, float pivotY, float pivotZ) {
        return rotate(0, degrees, axisX, axisY, axisZ, pivotX, pivotY, pivotZ);
    }

    /**
     * Turns from one angle to another around an axis through a pivot.
     */
    static Transform rotate(float fromDegrees, float toDegrees, float axisX, float axisY, float axisZ, float pivotX, float pivotY, float pivotZ) {
        return (matrix, progress) -> matrix.translate(pivotX, pivotY, pivotZ)
            .rotate((float) Math.toRadians(fromDegrees + (toDegrees - fromDegrees) * progress), axisX, axisY, axisZ)
            .translate(-pivotX, -pivotY, -pivotZ);
    }

    /**
     * Moves by up to the offset (1.12.2: Translation).
     */
    static Transform translate(float x, float y, float z) {
        return (matrix, progress) -> matrix.translate(x * progress, y * progress, z * progress);
    }

    /**
     * Scales down or up to the factors, from an anchor point (1.12.2: Scale, or vertices moved towards a side).
     */
    static Transform scale(float x, float y, float z, float anchorX, float anchorY, float anchorZ) {
        return (matrix, progress) -> matrix.translate(anchorX, anchorY, anchorZ)
            .scale(1 + (x - 1) * progress, 1 + (y - 1) * progress, 1 + (z - 1) * progress)
            .translate(-anchorX, -anchorY, -anchorZ);
    }
}
