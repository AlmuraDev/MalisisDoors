package net.malisis.doors.movement;

import java.util.List;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * Fades away (1.12.2: VanishingDoorMovement). Open, it keeps its outline, to be clicked shut, and can be walked through.
 */
public class VanishingDoorMovement implements IDoorMovement {
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return getClosedBox(door, top);
    }

    @Override
    public boolean hasOpenCollision(DoorBlockEntity door, boolean top) {
        return false;
    }

    @Override
    public float getAlpha(DoorBlockEntity door, float progress) {
        return 1 - progress;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        return List.of();
    }
}
