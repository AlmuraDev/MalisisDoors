package net.malisis.doors.client;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.block.MalisisDoorBlock;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorParts;
import net.malisis.doors.movement.DoorShapes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws an animated door (1.12.2: DoorRenderer): two panels, one per half, turned to the door's facing and moved by its movement.
 * <p>
 * Each half uses its own texture on its faces (block/[name]_upper and _lower) and strips of the side texture (block/[name]_side)
 * on its edges, mirrored with the hinge.
 */
public class DoorRenderer implements BlockEntityRenderer<DoorBlockEntity, DoorRenderer.State> {
    /** The width of one strip of the side texture. */
    private static final float SIDE_STRIP = 3F / 16F;

    private final SpriteGetter sprites;
    private final Map<String, Textures> textures = new HashMap<>();

    public DoorRenderer(BlockEntityRendererProvider.Context context) {
        sprites = context.sprites();
    }

    public static class State extends BlockEntityRenderState {
        public String textureName = "";
        public boolean hingeLeft;
        public int topLight;
        public final Matrix4f bottom = new Matrix4f();
        public final Matrix4f top = new Matrix4f();
    }

    private record Textures(TextureAtlasSprite upper, TextureAtlasSprite lower, TextureAtlasSprite side) {}

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DoorBlockEntity door, State state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(door, state, partialTick, cameraPosition, breakProgress);
        state.textureName = door.getBlockState().getBlock() instanceof MalisisDoorBlock block ? block.getTextureName() : "";
        state.hingeLeft = door.isHingeLeft();
        state.topLight = door.getLevel() != null ? LightCoordsUtil.getLightCoords(door.getLevel(), door.getBlockPos().above()) : state.lightCoords;

        // Turned to the facing around the block center, then moved to the middle of the block when centered
        Matrix4f base = new Matrix4f()
            .translate(0.5F, 0, 0.5F)
            .rotateY((float) Math.toRadians(DoorShapes.facingAngle(door.getFacing())))
            .translate(-0.5F, 0, -0.5F);
        if (door.isCentered()) {
            base.translate(0, 0, DoorShapes.CENTER_OFFSET);
        }
        float progress = door.getOpenProgress(partialTick);
        List<PartAnimation> animations = door.getMovement().getAnimations(door);
        animate(state.bottom.set(base), DoorParts.BOTTOM, animations, progress);
        animate(state.top.set(base), DoorParts.TOP, animations, progress);
    }

    private static void animate(Matrix4f matrix, String part, List<PartAnimation> animations, float progress) {
        for (PartAnimation animation : animations) {
            if (animation.appliesTo(part)) {
                animation.transform().apply(matrix, progress);
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox(DoorBlockEntity door) {
        // Doors are two blocks high and some move a block or more out of their own
        return new AABB(door.getBlockPos()).inflate(1, 0, 1).expandTowards(0, 2, 0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Textures doorTextures = getTextures(state.textureName);
        poseStack.pushPose();
        poseStack.mulPose(state.bottom);
        submitHalf(poseStack, collector, doorTextures.lower(), doorTextures.side(), false, state.hingeLeft, state.lightCoords);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.mulPose(state.top);
        submitHalf(poseStack, collector, doorTextures.upper(), doorTextures.side(), true, state.hingeLeft, state.topLight);
        poseStack.popPose();
    }

    private Textures getTextures(String name) {
        return textures.computeIfAbsent(name, n -> new Textures(sprite(n + "_upper"), sprite(n + "_lower"), sprite(n + "_side")));
    }

    private TextureAtlasSprite sprite(String path) {
        return sprites.get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, MalisisDoors.id("block/" + path)));
    }

    /**
     * Draws one half: a door-thick panel, its faces with the half's texture, its edges with strips of the side texture.
     */
    private static void submitHalf(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite face, TextureAtlasSprite side,
                                   boolean top, boolean hingeLeft, int light) {
        float x0 = 0, x1 = 1;
        float y0 = top ? 1 : 0, y1 = y0 + 1;
        // Slightly thinner than the door width, so it doesn't flicker against the blocks around it
        float z0 = DOOR_WIDTH * 0.0025F, z1 = DOOR_WIDTH * 0.9975F;
        // The side texture's strips: 0 top and bottom edges, 1 and 2 the upper half's sides, 3 and 4 the lower half's
        int west = top ? 1 : 3, east = top ? 2 : 4;
        if (hingeLeft) {
            int swap = west;
            west = east;
            east = swap;
        }
        int westStrip = west, eastStrip = east;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(face.atlasLocation()), (pose, buffer) -> {
            // North and south: the whole texture, mirrored with the hinge
            quad(pose, buffer, light, 0, 0, -1, uv(face, 0, 1, hingeLeft), x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
            quad(pose, buffer, light, 0, 0, 1, uv(face, 0, 1, hingeLeft), x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
            // West and east: a strip each
            quad(pose, buffer, light, -1, 0, 0, strip(side, westStrip), x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
            quad(pose, buffer, light, 1, 0, 0, strip(side, eastStrip), x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
            // Up and down: the first strip, lying along the door
            quad(pose, buffer, light, 0, 1, 0, lyingStrip(side, hingeLeft), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
            quad(pose, buffer, light, 0, -1, 0, lyingStrip(side, hingeLeft), x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
        });
    }

    /**
     * The UVs of the four corners (top left, bottom left, bottom right, top right as seen from outside) for part of a texture.
     */
    private static float[] uv(TextureAtlasSprite sprite, float from, float to, boolean flip) {
        float u0 = sprite.getU(flip ? to : from), u1 = sprite.getU(flip ? from : to);
        float v0 = sprite.getV0(), v1 = sprite.getV1();
        return new float[] { u0, v0, u0, v1, u1, v1, u1, v0 };
    }

    private static float[] strip(TextureAtlasSprite side, int strip) {
        return uv(side, strip * SIDE_STRIP, (strip + 1) * SIDE_STRIP, false);
    }

    /**
     * The first strip turned a quarter, so its length runs along the door's top and bottom edges.
     */
    private static float[] lyingStrip(TextureAtlasSprite side, boolean flip) {
        float u0 = side.getU(0), u1 = side.getU(SIDE_STRIP);
        float v0 = side.getV(flip ? 1 : 0), v1 = side.getV(flip ? 0 : 1);
        return new float[] { u0, v0, u1, v0, u1, v1, u0, v1 };
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, int nx, int ny, int nz, float[] uv, float... corners) {
        for (int corner = 0; corner < 4; ++corner) {
            buffer.addVertex(pose, corners[corner * 3], corners[corner * 3 + 1], corners[corner * 3 + 2])
                .setColor(0xFFFFFFFF)
                .setUv(uv[corner * 2], uv[corner * 2 + 1])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
        }
    }
}
