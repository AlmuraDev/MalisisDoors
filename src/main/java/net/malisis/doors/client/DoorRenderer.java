package net.malisis.doors.client;

import static net.malisis.doors.movement.DoorShapes.DOOR_WIDTH;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.malisis.doors.MalisisDoors;
import net.malisis.doors.animation.PartAnimation;
import net.malisis.doors.animation.Transform;
import net.malisis.doors.block.BigDoorBlock;
import net.malisis.doors.block.GarageDoorBlock;
import net.malisis.doors.registry.MDDataComponents.CustomDoorMaterials;
import net.malisis.doors.block.IDoorBlock;
import net.malisis.doors.block.RustyHatchBlock;
import net.malisis.doors.movement.RustyHatchMovement;
import net.minecraft.resources.Identifier;
import net.malisis.doors.block.IDoorBlock.DoorModel;
import net.malisis.doors.blockentity.DoorBlockEntity;
import net.malisis.doors.movement.DoorParts;
import net.malisis.doors.movement.DoorShapes;
import net.malisis.doors.movement.FenceGateMovement;
import net.malisis.doors.movement.SlidingTrapDoorMovement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.malisis.doors.vanilla.VanillaDoors;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the animated blocks (1.12.2: DoorRenderer, TrapDoorRenderer, FenceGateRenderer, SaloonDoorRenderer, VerticalHatchRenderer):
 * their parts turned to the block's facing and moved by its movement, drawn the way the block asks ({@link DoorModel}).
 */
public class DoorRenderer implements BlockEntityRenderer<DoorBlockEntity, DoorRenderer.State> {
    /** The width of one strip of a door's side texture. */
    private static final float SIDE_STRIP = 3F / 16F;
    /** How far a fence gate is lowered in a wall, like vanilla's. */
    private static final float IN_WALL_DROP = 3F / 16F;

    private final SpriteGetter sprites;
    private final Map<String, TextureAtlasSprite> spriteCache = new HashMap<>();
    private final Map<String, ObjModel> models = new HashMap<>();

    public DoorRenderer(BlockEntityRendererProvider.Context context) {
        sprites = context.sprites();
    }

    public static class State extends BlockEntityRenderState {
        public DoorModel model = DoorModel.PANELS;
        public String textureName = "";
        @Nullable
        public String objModel;
        public boolean hingeLeft;
        public int topLight;
        /** The closed slab of a trapdoor. */
        public AABB slab = new AABB(0, 0, 0, 1, 1, 1);
        /** The fence gate's look: the blocks around it, or its own texture when null. */
        @Nullable
        public TextureAtlasSprite camo;
        public int camoColor = 0xFFFFFFFF;
        /** The look of a carriage door's frame: the block it was crafted with. */
        @Nullable
        public TextureAtlasSprite frame;
        /** Each part's place, by part name. */
        public final Map<String, Matrix4f> parts = new HashMap<>();
        /** A custom door's frame, top and bottom textures and colors. */
        public final TextureAtlasSprite[] custom = new TextureAtlasSprite[3];
        public final int[] customColors = new int[3];
        /** Whether a garage door panel is the top of its column. */
        public boolean garageTop;
        /** Where a rusty hatch's rungs are drawn. */
        public final List<Matrix4f> rungs = new ArrayList<>();
        /** How opaque the door is: below 1 while a vanishing door fades. */
        public float alpha = 1;
        /** A vanilla door's or trapdoor's closed block model: its bottom half (or the trapdoor), and a door's top half. */
        public final List<BlockStateModelPart> vanillaLower = new ArrayList<>();
        public final List<BlockStateModelPart> vanillaUpper = new ArrayList<>();
        /** Turns a block model, already turned to the facing, back to the door's own frame. */
        public final Matrix4f unturn = new Matrix4f();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DoorBlockEntity door, State state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(door, state, partialTick, cameraPosition, breakProgress);
        BlockState blockState = door.getBlockState();
        if (!(blockState.getBlock() instanceof IDoorBlock block)) {
            state.parts.clear();
            return;
        }
        Level level = door.getLevel();
        state.model = block.getDoorModel();
        state.textureName = block.getTextureName();
        state.objModel = block.getObjModel();
        state.hingeLeft = door.isHingeLeft();
        state.topLight = level != null ? LightCoordsUtil.getLightCoords(level, door.getBlockPos().above()) : state.lightCoords;
        if (state.model == DoorModel.TRAPDOOR) {
            state.slab = SlidingTrapDoorMovement.slab(door);
        }
        if (state.model == DoorModel.FENCE_GATE) {
            if (VanillaDoors.isAnimated(blockState.getBlock())) {
                // A vanilla gate looks like its own planks
                state.camo = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(blockState).sprite();
                state.camoColor = 0xFFFFFFFF;
            } else {
                findCamo(door, state);
            }
        }
        state.vanillaLower.clear();
        state.vanillaUpper.clear();
        if (state.model == DoorModel.VANILLA) {
            collectVanillaModel(door, blockState, state);
        }
        if (block instanceof BigDoorBlock bigDoor) {
            state.textureName = bigDoor.getWoodTexture(door.getWood());
            state.frame = null;
            if (state.model == DoorModel.OBJ && level instanceof BlockAndTintGetter tintGetter) {
                // 1.12.2's frame default was quartz
                BlockState frame = door.getFrame() != null ? door.getFrame() : Blocks.QUARTZ_BLOCK.defaultBlockState();
                state.frame = Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(frame, tintGetter, door.getBlockPos()).sprite();
            }
        }

        // Turned to the facing around the block center, moved to the middle of the block when centered, lowered in walls
        float facingAngle = (float) Math.toRadians(DoorShapes.facingAngle(door.getFacing()));
        Matrix4f base = new Matrix4f()
            .translate(0.5F, 0, 0.5F)
            .rotateY(facingAngle)
            .translate(-0.5F, 0, -0.5F);
        state.unturn.identity().translate(0.5F, 0, 0.5F).rotateY(-facingAngle).translate(-0.5F, 0, -0.5F);
        if (door.isCentered()) {
            base.translate(0, 0, DoorShapes.CENTER_OFFSET);
        }
        if (blockState.hasProperty(FenceGateBlock.IN_WALL) && blockState.getValue(FenceGateBlock.IN_WALL)) {
            base.translate(0, -IN_WALL_DROP, 0);
        }
        if (state.model == DoorModel.CUSTOM && level instanceof BlockAndTintGetter tintGetter) {
            // 1.12.2's defaults: a planks frame and glass panels
            CustomDoorMaterials materials = door.getMaterials();
            BlockState[] looks = materials != null ? new BlockState[] { materials.frame(), materials.top(), materials.bottom() }
                : new BlockState[] { Blocks.OAK_PLANKS.defaultBlockState(), Blocks.GLASS.defaultBlockState(), Blocks.GLASS.defaultBlockState() };
            Minecraft minecraft = Minecraft.getInstance();
            for (int i = 0; i < 3; i++) {
                state.custom[i] = minecraft.getModelManager().getBlockStateModelSet().getParticleMaterial(looks[i], tintGetter, door.getBlockPos()).sprite();
                BlockTintSource tint = minecraft.getBlockColors().getTintSource(looks[i], 0);
                state.customColors[i] = tint != null ? 0xFF000000 | tint.colorInWorld(looks[i], tintGetter, door.getBlockPos()) : 0xFFFFFFFF;
            }
        }
        state.garageTop = level != null && blockState.getBlock() instanceof GarageDoorBlock
            && GarageDoorBlock.getTop(level, door.getBlockPos(), door.getFacing()).equals(door.getBlockPos());
        state.rungs.clear();
        if (blockState.getBlock() instanceof RustyHatchBlock && level != null) {
            // The shaft's rungs: the model's ladder in each block that has them, placed like 1.12.2's rusty ladder
            for (RustyHatchBlock.Cell cell : RustyHatchBlock.cells(blockState)) {
                if (RustyHatchBlock.hasRungs(level, door.getBlockPos(), blockState, cell)) {
                    state.rungs.add(new Matrix4f(base).translate(cell.x(), cell.y(), cell.z())
                        .translate(0.5F, 0, 0.5F).rotateY((float) Math.toRadians(-90)).translate(-0.5F, 0, -0.5F).translate(-1, 0, 0));
                }
            }
        }
        Transform modelTransform = door.getMovement().getModelTransform(door);
        if (modelTransform != null) {
            modelTransform.apply(base, 1);
        }

        float progress = door.getOpenProgress(partialTick);
        state.alpha = Math.clamp(door.getMovement().getAlpha(door, progress), 0F, 1F);
        List<PartAnimation> animations = door.getMovement().getAnimations(door);
        state.parts.clear();
        for (String part : partNames(state)) {
            Matrix4f matrix = new Matrix4f(base);
            for (PartAnimation animation : animations) {
                if (animation.appliesTo(part)) {
                    animation.transform().apply(matrix, progress);
                }
            }
            state.parts.put(part, matrix);
        }
    }

    private List<String> partNames(State state) {
        return switch (state.model) {
            case PANELS, CUSTOM -> List.of(DoorParts.BOTTOM, DoorParts.TOP);
            case OBJ -> state.objModel != null ? new ArrayList<>(getModel(state.objModel).parts().keySet()) : List.of();
            case TRAPDOOR -> List.of(DoorParts.BOTTOM);
            case FENCE_GATE -> List.of(FenceGateMovement.LEFT, FenceGateMovement.RIGHT);
            case BIG_3X3 -> List.of(LEFT_LEAF, RIGHT_LEAF);
            case RUSTY_HATCH -> List.of(RustyHatchMovement.DOOR, RustyHatchMovement.HANDLE, FRAME);
            case GARAGE -> List.of(GARAGE_PANEL);
            case VANILLA -> state.vanillaUpper.isEmpty() ? List.of(DoorParts.BOTTOM) : List.of(DoorParts.BOTTOM, DoorParts.TOP);
        };
    }

    /**
     * Gets a vanilla door's or trapdoor's model as it is closed (the movement opens it): the halves of a door, or the trapdoor.
     */
    private static void collectVanillaModel(DoorBlockEntity door, BlockState blockState, State state) {
        BlockAndTintGetter level = door.getLevel() instanceof BlockAndTintGetter getter ? getter : BlockAndTintGetter.EMPTY;
        BlockState closed = blockState.hasProperty(BlockStateProperties.OPEN) ? blockState.setValue(BlockStateProperties.OPEN, false) : blockState;
        BlockPos pos = door.getBlockPos();
        collectParts(level, pos, closed, state.vanillaLower);
        if (closed.getBlock() instanceof DoorBlock) {
            collectParts(level, pos.above(), closed.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), state.vanillaUpper);
        }
    }

    private static void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState blockState, List<BlockStateModelPart> parts) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(blockState);
        model.collectParts(level, pos, blockState, RandomSource.create(blockState.getSeed(pos)), parts);
    }

    /**
     * Draws a vanilla door's halves, or a trapdoor, from their block models moved by the movement. The models are turned to the
     * facing already, so they are turned back to the door's frame first; a door's top half is a block up in that frame.
     */
    private static void submitVanilla(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        if (state.alpha <= 0) {
            return;
        }
        submitVanillaPart(state, DoorParts.BOTTOM, state.vanillaLower, 0, state.lightCoords, poseStack, collector);
        submitVanillaPart(state, DoorParts.TOP, state.vanillaUpper, 1, state.topLight, poseStack, collector);
    }

    private static void submitVanillaPart(State state, String part, List<BlockStateModelPart> model, float lift, int light, PoseStack poseStack,
                                          SubmitNodeCollector collector) {
        Matrix4f matrix = state.parts.get(part);
        if (matrix == null || model.isEmpty()) {
            return;
        }
        poseStack.pushPose();
        poseStack.mulPose(matrix);
        poseStack.translate(0, lift, 0);
        poseStack.mulPose(state.unturn);
        collector.submitBlockModel(poseStack, Sheets.cutoutBlockItemSheet(), new ArrayList<>(model), BlockModelRenderState.EMPTY_TINTS, light,
            OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    /**
     * A fence gate looks like the blocks on both its sides when they are the same (past a double gate), like 1.12.2's camo gate.
     */
    private static void findCamo(DoorBlockEntity door, State state) {
        state.camo = null;
        state.camoColor = 0xFFFFFFFF;
        if (!(door.getLevel() instanceof BlockAndTintGetter level)) {
            return;
        }
        Direction side = door.getFacing().getClockWise();
        DoorBlockEntity other = door.getDoubleDoor();
        BlockPos first = beside(door, other, side);
        BlockPos second = beside(door, other, side.getOpposite());
        BlockState firstState = level.getBlockState(first);
        if (firstState.isAir() || !firstState.equals(level.getBlockState(second))) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        state.camo = minecraft.getModelManager().getBlockStateModelSet().getParticleMaterial(firstState, level, first).sprite();
        BlockTintSource tint = minecraft.getBlockColors().getTintSource(firstState, 0);
        if (tint != null) {
            state.camoColor = 0xFF000000 | tint.colorInWorld(firstState, level, first);
        }
    }

    /**
     * The block beside the gate on one side, past its double gate if it is that way.
     */
    private static BlockPos beside(DoorBlockEntity door, @Nullable DoorBlockEntity other, Direction direction) {
        BlockPos pos = door.getBlockPos().relative(direction);
        return other != null && other.getBlockPos().equals(pos) ? pos.relative(direction) : pos;
    }

    private ObjModel getModel(String name) {
        return models.computeIfAbsent(name, ObjModel::load);
    }

    @Override
    public AABB getRenderBoundingBox(DoorBlockEntity door) {
        // Doors are two blocks high and some move a block or more out of their own; big doors are up to 4 wide and 5 high
        Block block = door.getBlockState().getBlock();
        if (block instanceof BigDoorBlock) {
            return new AABB(door.getBlockPos()).inflate(5, 0, 5).expandTowards(0, 5, 0);
        }
        if (block instanceof GarageDoorBlock) {
            // Panels roll back along the ceiling, as far as their column is high
            return new AABB(door.getBlockPos()).inflate(16, 0, 16).expandTowards(0, 16, 0);
        }
        // A rusty hatch's shaft goes 2 blocks up or down; a double door's leaf can cross the other door's block
        return block instanceof RustyHatchBlock ? new AABB(door.getBlockPos()).inflate(2, 3, 2)
            : new AABB(door.getBlockPos()).inflate(2, 1, 2).expandTowards(0, 2, 0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        switch (state.model) {
            case VANILLA -> submitVanilla(state, poseStack, collector);
            case PANELS -> submitPanels(state, poseStack, collector);
            case OBJ -> submitObj(state, poseStack, collector);
            case RUSTY_HATCH -> submitRustyHatch(state, poseStack, collector);
            case CUSTOM -> {
                for (String half : List.of(DoorParts.BOTTOM, DoorParts.TOP)) {
                    boolean top = half.equals(DoorParts.TOP);
                    int light = top ? state.topLight : state.lightCoords;
                    submitPart(state, half, poseStack, collector, state.custom[0], state.customColors[0], light,
                        (pose, buffer, s, color, l) -> customFrame(pose, buffer, s, color, l, top));
                    submitPart(state, half, poseStack, collector, state.custom[top ? 1 : 2], state.customColors[top ? 1 : 2], light,
                        (pose, buffer, s, color, l) -> box(pose, buffer, s, color, l, top
                            ? new AABB(CUSTOM_FRAME, 1, DOOR_WIDTH * 0.2F, 1 - CUSTOM_FRAME, 2 - CUSTOM_FRAME, DOOR_WIDTH * 0.8F)
                            : new AABB(CUSTOM_FRAME, CUSTOM_FRAME, DOOR_WIDTH * 0.2F, 1 - CUSTOM_FRAME, 1, DOOR_WIDTH * 0.8F)));
                }
            }
            case GARAGE -> {
                TextureAtlasSprite base = sprite(state.textureName);
                TextureAtlasSprite front = state.garageTop ? sprite(state.textureName + "_top") : base;
                submitPart(state, GARAGE_PANEL, poseStack, collector, base, 0xFFFFFFFF, state.lightCoords,
                    (pose, buffer, s, color, light) -> garagePanel(pose, buffer, base, front, color, light));
            }
            case TRAPDOOR -> submitPart(state, DoorParts.BOTTOM, poseStack, collector, sprite(state.textureName), 0xFFFFFFFF, state.lightCoords,
                (pose, buffer, sprite, color, light) -> box(pose, buffer, sprite, color, light, state.slab));
            case FENCE_GATE -> {
                TextureAtlasSprite sprite = state.camo != null ? state.camo : sprite(state.textureName);
                for (String half : List.of(FenceGateMovement.LEFT, FenceGateMovement.RIGHT)) {
                    boolean left = half.equals(FenceGateMovement.LEFT);
                    submitPart(state, half, poseStack, collector, sprite, state.camoColor, state.lightCoords,
                        (pose, buffer, s, color, light) -> fenceGateHalf(pose, buffer, s, color, light, left));
                }
            }
            case BIG_3X3 -> {
                TextureAtlasSprite sprite = sprite(state.textureName);
                submitPart(state, LEFT_LEAF, poseStack, collector, sprite, 0xFFFFFFFF, state.lightCoords,
                    (pose, buffer, s, color, light) -> leaf3x3(pose, buffer, s, color, light, -1, 0.5F));
                submitPart(state, RIGHT_LEAF, poseStack, collector, sprite, 0xFFFFFFFF, state.lightCoords,
                    (pose, buffer, s, color, light) -> leaf3x3(pose, buffer, s, color, light, 0.5F, 2));
            }
        }
    }

    /** The width of a custom door's frame (1.12.2: CustomDoorRenderer). */
    private static final float CUSTOM_FRAME = 1 / 8F;

    /**
     * One half of a custom door's frame: the two sides, and the bottom or top bar.
     */
    private static void customFrame(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light, boolean top) {
        float y0 = top ? 1 : 0, y1 = y0 + 1, z0 = DOOR_WIDTH * 0.0025F, z1 = DOOR_WIDTH * 0.9975F;
        box(pose, buffer, sprite, color, light, new AABB(0, y0, z0, CUSTOM_FRAME, y1, z1));
        box(pose, buffer, sprite, color, light, new AABB(1 - CUSTOM_FRAME, y0, z0, 1, y1, z1));
        box(pose, buffer, sprite, color, light, top ? new AABB(CUSTOM_FRAME, y1 - CUSTOM_FRAME, z0, 1 - CUSTOM_FRAME, y1, z1)
            : new AABB(CUSTOM_FRAME, y0, z0, 1 - CUSTOM_FRAME, y0 + CUSTOM_FRAME, z1));
    }

    private static final String GARAGE_PANEL = "panel";

    /**
     * A garage door panel in the middle of its block: the front and back with the panel's face texture, the rest with its own.
     */
    private static void garagePanel(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite base, TextureAtlasSprite front, int color, int light) {
        float x0 = inMin(0), x1 = inMax(1), y0 = inMin(0), y1 = inMax(1), z0 = 0.5F - DOOR_WIDTH / 2, z1 = 0.5F + DOOR_WIDTH / 2;
        quad(pose, buffer, color, light, 0, 0, -1, area(front, 0, 0, 1, 1), x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, buffer, color, light, 0, 0, 1, area(front, 0, 0, 1, 1), x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(pose, buffer, color, light, -1, 0, 0, area(base, z0, 0, z1, 1), x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, buffer, color, light, 1, 0, 0, area(base, z0, 0, z1, 1), x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(pose, buffer, color, light, 0, 1, 0, area(base, 0, z0, 1, z1), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, buffer, color, light, 0, -1, 0, area(base, 0, z0, 1, z1), x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    private static final String LEFT_LEAF = "left";
    private static final String RIGHT_LEAF = "right";

    /**
     * One leaf of a 3x3 door, at the south edge of its row of blocks; one texture spans the whole door (1.12.2: Door3x3Renderer).
     */
    private static void leaf3x3(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light, float x0, float x1) {
        float y0 = inMin(0), y1 = inMax(3), z0 = 1 - DOOR_WIDTH * 0.9975F, z1 = 1 - DOOR_WIDTH * 0.0025F;
        // The door's texture coordinates: across the 3 blocks, from the top
        float u0 = (x0 + 1) / 3, u1 = (x1 + 1) / 3;
        x0 = inMin(x0);
        x1 = inMax(x1);
        quad(pose, buffer, color, light, 0, 0, -1, area(sprite, 1 - u1, 0, 1 - u0, 1), x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, buffer, color, light, 0, 0, 1, area(sprite, u0, 0, u1, 1), x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        float strip = DOOR_WIDTH / 3;
        quad(pose, buffer, color, light, -1, 0, 0, area(sprite, u0, 0, u0 + strip, 1), x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, buffer, color, light, 1, 0, 0, area(sprite, u1 - strip, 0, u1, 1), x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(pose, buffer, color, light, 0, 1, 0, area(sprite, u0, 0, u1, strip), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, buffer, color, light, 0, -1, 0, area(sprite, u0, 1 - strip, u1, 1), x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    @FunctionalInterface
    private interface Geometry {
        void draw(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light);
    }

    /**
     * Draws one moving part from both sides: through a door's glass, the far side of its frame shows. A fading door is drawn
     * translucent, with the fade in its color's alpha.
     */
    private static void submitPart(State state, String part, PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, int color,
                                   int light, Geometry geometry) {
        submitPart(state, part, poseStack, collector, sprite, color, light, false, geometry);
    }

    /**
     * @param translucent whether the part's texture is see-through in places (glass), else its pixels are solid or cut out
     */
    private static void submitPart(State state, String part, PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, int color,
                                   int light, boolean translucent, Geometry geometry) {
        Matrix4f matrix = state.parts.get(part);
        if (matrix == null || state.alpha <= 0) {
            return;
        }
        boolean blended = translucent || state.alpha < 1;
        int partColor = state.alpha < 1 ? (Math.round((color >>> 24) * state.alpha) << 24) | (color & 0xFFFFFF) : color;
        poseStack.pushPose();
        poseStack.mulPose(matrix);
        Identifier atlas = sprite.atlasLocation();
        collector.submitCustomGeometry(poseStack, blended ? RenderTypes.entityTranslucent(atlas) : RenderTypes.entityCutout(atlas),
            (pose, buffer) -> geometry.draw(pose, buffer, sprite, partColor, light));
        poseStack.popPose();
    }

    private TextureAtlasSprite sprite(String path) {
        return spriteCache.computeIfAbsent(path, p -> sprites.get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, MalisisDoors.id("block/" + p))));
    }

    //#region Door panels

    private void submitPanels(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        TextureAtlasSprite side = sprite(state.textureName + "_side");
        submitPart(state, DoorParts.BOTTOM, poseStack, collector, sprite(state.textureName + "_lower"), 0xFFFFFFFF, state.lightCoords,
            (pose, buffer, face, color, light) -> panel(pose, buffer, face, side, false, state.hingeLeft, color, light));
        submitPart(state, DoorParts.TOP, poseStack, collector, sprite(state.textureName + "_upper"), 0xFFFFFFFF, state.topLight,
            (pose, buffer, face, color, light) -> panel(pose, buffer, face, side, true, state.hingeLeft, color, light));
    }

    /**
     * One door half: a door-thick panel, its faces with the half's texture, its edges with strips of the side texture.
     */
    private static void panel(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite face, TextureAtlasSprite side, boolean top,
                              boolean hingeLeft, int color, int light) {
        float x0 = inMin(0), x1 = inMax(1);
        float y0 = inMin(top ? 1 : 0), y1 = inMax(top ? 2 : 1);
        // Slightly thinner than the door width, so it doesn't flicker against the blocks around it
        float z0 = DOOR_WIDTH * 0.0025F, z1 = DOOR_WIDTH * 0.9975F;
        // The side texture's strips: 0 top and bottom edges, 1 and 2 the upper half's sides, 3 and 4 the lower half's
        int west = top ? 1 : 3, east = top ? 2 : 4;
        if (hingeLeft) {
            int swap = west;
            west = east;
            east = swap;
        }
        // North and south: the whole texture, mirrored with the hinge
        quad(pose, buffer, color, light, 0, 0, -1, uv(face, 0, 1, hingeLeft), x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, buffer, color, light, 0, 0, 1, uv(face, 0, 1, hingeLeft), x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        // West and east: a strip each
        quad(pose, buffer, color, light, -1, 0, 0, strip(side, west), x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, buffer, color, light, 1, 0, 0, strip(side, east), x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        // Up and down: the first strip, lying along the door
        quad(pose, buffer, color, light, 0, 1, 0, lyingStrip(side, hingeLeft), x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, buffer, color, light, 0, -1, 0, lyingStrip(side, hingeLeft), x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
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

    //#end Door panels

    //#region OBJ models

    private static final String FRAME = "Frame";
    private static final String LADDER = "ladder";

    /**
     * The rusty hatch (1.12.2: RustyHatchRenderer): its frame looks like a furnace, the handle and rungs like rusty iron.
     */
    private void submitRustyHatch(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        if (state.objModel == null) {
            return;
        }
        Map<String, List<ObjModel.Quad>> parts = getModel(state.objModel).parts();
        TextureAtlasSprite handle = sprite("rusty_hatch_handle");
        Map<String, TextureAtlasSprite> textures = Map.of(RustyHatchMovement.DOOR, sprite(state.textureName), RustyHatchMovement.HANDLE, handle,
            FRAME, spriteCache.computeIfAbsent("minecraft:furnace_side",
                p -> sprites.get(new SpriteId(TextureAtlas.LOCATION_BLOCKS, Identifier.withDefaultNamespace("block/furnace_side")))));
        textures.forEach((part, texture) -> submitPart(state, part, poseStack, collector, texture, 0xFFFFFFFF, state.lightCoords,
            (pose, buffer, s, color, light) -> objQuads(pose, buffer, s, color, light, parts.getOrDefault(part, List.of()))));
        List<ObjModel.Quad> ladder = parts.getOrDefault(LADDER, List.of());
        for (Matrix4f rung : state.rungs) {
            poseStack.pushPose();
            poseStack.mulPose(rung);
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(handle.atlasLocation()),
                (pose, buffer) -> objQuads(pose, buffer, handle, 0xFFFFFFFF, state.lightCoords, ladder));
            poseStack.popPose();
        }
    }

    private static void objQuads(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light, List<ObjModel.Quad> quads) {
        for (ObjModel.Quad quad : quads) {
            objQuad(pose, buffer, sprite, color, light, quad.corners());
        }
    }

    private void submitObj(State state, PoseStack poseStack, SubmitNodeCollector collector) {
        if (state.objModel == null) {
            return;
        }
        TextureAtlasSprite texture = sprite(state.textureName);
        getModel(state.objModel).parts().forEach((part, quads) -> submitPart(state, part, poseStack, collector,
            // A carriage door's frame looks like the block it was crafted with
            part.equals("Frame") && state.frame != null ? state.frame : texture, 0xFFFFFFFF, state.lightCoords,
            // The hi-tech door's glass is half see-through
            part.startsWith("Glass"), (pose, buffer, s, color, light) -> objQuads(pose, buffer, s, color, light, quads)));
    }

    private static void objQuad(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light, float[][] corners) {
        // The face normal, from two edges
        float ax = corners[1][0] - corners[0][0], ay = corners[1][1] - corners[0][1], az = corners[1][2] - corners[0][2];
        float bx = corners[2][0] - corners[0][0], by = corners[2][1] - corners[0][1], bz = corners[2][2] - corners[0][2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 0) {
            nx /= length;
            ny /= length;
            nz /= length;
        }
        for (float[] corner : corners) {
            buffer.addVertex(pose, corner[0], corner[1], corner[2])
                .setColor(color)
                .setUv(sprite.getU(corner[3]), sprite.getV(corner[4]))
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
        }
    }

    //#end OBJ models

    //#region Boxes: trapdoors and fence gates

    /**
     * One fence gate half, along X through the middle of the block (1.12.2 FenceGateRenderer's shapes): the post, the inner upright and
     * two rails. The left half is the right one turned around the block center.
     */
    private static void fenceGateHalf(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light, boolean left) {
        float w = 0.125F, w2 = 0.1875F, z0 = 0.5F - w / 2, z1 = 0.5F + w / 2;
        AABB[] boxes = {
            // Post, inner upright, bottom rail, top rail
            new AABB(0, 0.3125F, z0, w, 1, z1),
            new AABB(0.5F - w, 0.375F, z0, 0.5F, 0.375F + 3 * w2, z1),
            new AABB(w, 0.375F, z0, 3 * w, 0.375F + w2, z1),
            new AABB(w, 0.375F + 2 * w2, z0, 3 * w, 0.375F + 3 * w2, z1)
        };
        for (AABB box : boxes) {
            box(pose, buffer, sprite, color, light, left ? new AABB(1 - box.maxX, box.minY, 1 - box.maxZ, 1 - box.minX, box.maxY, 1 - box.minZ) : box);
        }
    }

    /**
     * A box with the texture mapped by position, like a block model's default UVs.
     */
    private static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite, int color, int light, AABB box) {
        float x0 = (float) box.minX, y0 = (float) box.minY, z0 = (float) box.minZ;
        float x1 = (float) box.maxX, y1 = (float) box.maxY, z1 = (float) box.maxZ;
        float[] north = area(sprite, 1 - x1, 1 - y1, 1 - x0, 1 - y0), south = area(sprite, x0, 1 - y1, x1, 1 - y0);
        float[] west = area(sprite, z0, 1 - y1, z1, 1 - y0), east = area(sprite, 1 - z1, 1 - y1, 1 - z0, 1 - y0);
        float[] up = area(sprite, x0, z0, x1, z1), down = area(sprite, x0, 1 - z1, x1, 1 - z0);
        // The texture stays mapped by position; only the faces move in off the block edges
        x0 = inMin(x0);
        y0 = inMin(y0);
        z0 = inMin(z0);
        x1 = inMax(x1);
        y1 = inMax(y1);
        z1 = inMax(z1);
        quad(pose, buffer, color, light, 0, 0, -1, north, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        quad(pose, buffer, color, light, 0, 0, 1, south, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        quad(pose, buffer, color, light, -1, 0, 0, west, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        quad(pose, buffer, color, light, 1, 0, 0, east, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        quad(pose, buffer, color, light, 0, 1, 0, up, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(pose, buffer, color, light, 0, -1, 0, down, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    /**
     * How far a face on a block edge moves into its box. Parts are drawn from both sides, so through glass a face lying on a block edge
     * shows its back against the neighbor's face in the same place (the ground under the door, the door beside it), and the two flicker.
     */
    private static final float EDGE_INSET = 1 / 512F;

    /** A box's low bound, moved in off a block edge. */
    private static float inMin(float value) {
        return value == Math.round(value) ? value + EDGE_INSET : value;
    }

    /** A box's high bound, moved in off a block edge. */
    private static float inMax(float value) {
        return value == Math.round(value) ? value - EDGE_INSET : value;
    }

    /**
     * The corner UVs for an area of the texture (0 to 1, wrapped into the texture when outside).
     */
    private static float[] area(TextureAtlasSprite sprite, float u0, float v0, float u1, float v1) {
        float su0 = sprite.getU(wrap(u0, u1, true)), su1 = sprite.getU(wrap(u0, u1, false));
        float sv0 = sprite.getV(wrap(v0, v1, true)), sv1 = sprite.getV(wrap(v0, v1, false));
        return new float[] { su0, sv0, su0, sv1, su1, sv1, su1, sv0 };
    }

    /**
     * Keeps an area inside the texture: boxes reaching out of the block reuse the texture.
     */
    private static float wrap(float from, float to, boolean start) {
        float shift = (float) Math.floor(Math.min(from, to));
        if (Math.max(from, to) - shift > 1) {
            shift = Math.max(from, to) - 1;
        }
        return Math.clamp((start ? from : to) - shift, 0F, 1F);
    }

    //#end Boxes

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int color, int light, int nx, int ny, int nz, float[] uv, float... corners) {
        for (int corner = 0; corner < 4; ++corner) {
            buffer.addVertex(pose, corners[corner * 3], corners[corner * 3 + 1], corners[corner * 3 + 2])
                .setColor(color)
                .setUv(uv[corner * 2], uv[corner * 2 + 1])
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
        }
    }
}
