package net.malisis.doors.animation;

import javax.annotation.Nullable;

/**
 * The transform of one part of a door, or of all its parts (1.12.2: an Animation of a model or of one of its shapes).
 *
 * @param part the part name, null for every part
 * @param transform how it moves
 */
public record PartAnimation(@Nullable String part, Transform transform) {
    public static PartAnimation all(Transform transform) {
        return new PartAnimation(null, transform);
    }

    public boolean appliesTo(String partName) {
        return part == null || part.equals(partName);
    }
}
