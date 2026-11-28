package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The hi-tech door (1.12.2: hitechdoor.obj.anim): the latch in the middle turns a quarter, then the two leaves slide apart into the
 * walls, each taking half the latch. Closing plays it backwards. The door has its shapes from its block.
 */
public class HitechDoorMovement implements IDoorMovement {
    /** The opening time: 6 ticks for the latch, 15 for the leaves. */
    public static final int OPENING_TIME = 21;
    private static final float LATCH_END = 6F / OPENING_TIME;
    private static final float SLIDE = 1.3125F;

    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        Transform left = Transform.translate(-SLIDE, 0, 0).during(LATCH_END, 1);
        Transform right = Transform.translate(SLIDE, 0, 0).during(LATCH_END, 1);
        Transform latch = Transform.rotate(90, 0, 0, 1, 0.5F, 1, 0.5F).during(0, LATCH_END);
        return List.of(new PartAnimation("DoorLeft", left), new PartAnimation("GlassLeft", left),
            new PartAnimation("DoorRight", right), new PartAnimation("GlassRight", right),
            new PartAnimation("LatchTop", left.then(latch)), new PartAnimation("LatchBottom", right.then(latch)));
    }
}
