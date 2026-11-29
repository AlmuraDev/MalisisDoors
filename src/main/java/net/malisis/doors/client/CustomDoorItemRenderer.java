package net.malisis.doors.client;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.function.Consumer;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;

import net.malisis.doors.registry.MDDataComponents;
import net.malisis.doors.registry.MDDataComponents.CustomDoorMaterials;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Draws a custom door item as the door it places: its frame and panels with the textures of the blocks it was made of (planks and
 * glass, 1.12.2's defaults, when it has none).
 */
public class CustomDoorItemRenderer implements SpecialModelRenderer<CustomDoorMaterials> {
    private static final CustomDoorMaterials DEFAULT = new CustomDoorMaterials(Blocks.OAK_PLANKS.defaultBlockState(),
        Blocks.GLASS.defaultBlockState(), Blocks.GLASS.defaultBlockState());

    @Nullable
    @Override
    public CustomDoorMaterials extractArgument(ItemStack stack) {
        return stack.get(MDDataComponents.CUSTOM_DOOR.get());
    }

    @Override
    public void submit(@Nullable CustomDoorMaterials materials, PoseStack poseStack, SubmitNodeCollector collector, int lightCoords,
                       int overlayCoords, boolean hasFoil, int outlineColor) {
        CustomDoorMaterials shown = materials != null ? materials : DEFAULT;
        float frame = DoorRenderer.CUSTOM_FRAME;
        for (boolean top : new boolean[] { false, true }) {
            BlockState panel = top ? shown.top() : shown.bottom();
            submit(poseStack, collector, shown.frame(), lightCoords,
                (pose, buffer, sprite, color) -> DoorRenderer.customFrame(pose, buffer, sprite, color, lightCoords, top));
            AABB box = top ? new AABB(frame, 1, DOOR_WIDTH * 0.2F, 1 - frame, 2 - frame, DOOR_WIDTH * 0.8F)
                : new AABB(frame, frame, DOOR_WIDTH * 0.2F, 1 - frame, 1, DOOR_WIDTH * 0.8F);
            submit(poseStack, collector, panel, lightCoords, (pose, buffer, sprite, color) -> DoorRenderer.box(pose, buffer, sprite, color, lightCoords, box));
        }
    }

    @FunctionalInterface
    private interface Geometry {
        void draw(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buffer, TextureAtlasSprite sprite, int color);
    }

    /**
     * Draws part of the door with a block's look: its particle texture and tint. Glass and the like are see-through.
     */
    private static void submit(PoseStack poseStack, SubmitNodeCollector collector, BlockState look, int light, Geometry geometry) {
        Minecraft minecraft = Minecraft.getInstance();
        TextureAtlasSprite sprite = minecraft.getModelManager().getBlockStateModelSet().getParticleMaterial(look).sprite();
        BlockTintSource tint = minecraft.getBlockColors().getTintSource(look, 0);
        int color = tint != null ? 0xFF000000 | tint.color(look) : 0xFFFFFFFF;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(sprite.atlasLocation()),
            (pose, buffer) -> geometry.draw(pose, buffer, sprite, color));
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        for (float y : new float[] { 0, 2 }) {
            output.accept(new Vector3f(0, y, 0));
            output.accept(new Vector3f(1, y, DOOR_WIDTH));
        }
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<CustomDoorMaterials> {
        public static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public CustomDoorItemRenderer bake(SpecialModelRenderer.BakingContext context) {
            return new CustomDoorItemRenderer();
        }
    }
}
