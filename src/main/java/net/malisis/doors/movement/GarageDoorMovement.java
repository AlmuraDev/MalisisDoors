package net.malisis.doors.movement;

import java.util.List;

import javax.annotation.Nullable;

import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.block.GarageDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

/**
 * A garage door panel: it rises to the top of its column, tips over onto the ceiling and rolls back along it, behind the panels
 * that went before (1.12.2: GarageDoorRenderer's animation). Each of a column's n panels takes 1/n of the movement per block.
 */
public class GarageDoorMovement implements IDoorMovement {
    @Nullable
    @Override
    public AABB getOpenBox(DoorBlockEntity door, boolean top) {
        return null;
    }

    @Override
    public List<PartAnimation> getAnimations(DoorBlockEntity door) {
        if (door.getLevel() == null) {
            return List.of();
        }
        BlockPos top = GarageDoorBlock.getTop(door.getLevel(), door.getBlockPos(), door.getFacing());
        int panels = GarageDoorBlock.getColumn(door.getLevel(), top, door.getFacing()).size();
        int below = top.getY() - door.getBlockPos().getY();
        int behind = panels - below - 1;
        float step = 1F / Math.max(1, panels);
        // Up to the top, over onto the ceiling, back along it (the roll is along the tipped panel, so along the ceiling)
        Transform movement = Transform.translate(0, 1, 0).then(Transform.rotate(-90, 1, 0, 0, 0, 0, 0.5F)).during(below * step, (below + 1) * step);
        if (below > 0) {
            movement = Transform.translate(0, below, 0).during(0, below * step).then(movement);
        }
        if (behind > 0) {
            movement = movement.then(Transform.translate(0, behind, 0).during((below + 1) * step, 1));
        }
        return List.of(PartAnimation.all(movement));
    }
}
