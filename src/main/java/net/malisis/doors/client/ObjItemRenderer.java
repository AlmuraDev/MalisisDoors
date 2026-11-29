package net.malisis.doors.client;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.malisis.doors.MalisisDoors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;

/**
 * Draws an item as its door's OBJ model, or one part of it (1.12.2 drew the hi-tech door, reinforced door and rusty handle items as
 * their models). The item definition's transformation fits the model into the item's block; its base model gives the display
 * transforms and particle.
 */
public class ObjItemRenderer implements NoDataSpecialModelRenderer {
    private final String modelName;
    private final Optional<String> part;
    private final SpriteGetter sprites;
    private final SpriteId spriteId;
    private TextureAtlasSprite sprite;
    private ObjModel model;

    private ObjItemRenderer(String modelName, Optional<String> part, SpriteGetter sprites, SpriteId spriteId) {
        this.modelName = modelName;
        this.part = part;
        this.sprites = sprites;
        this.spriteId = spriteId;
    }

    /**
     * The texture, looked up the first time it is drawn: item models are baked before the block atlas is stitched, and a
     * lookup then fails with "Atlas not initialized" and leaves the item without a model (DoorRenderer looks up the same way).
     */
    private TextureAtlasSprite sprite() {
        if (sprite == null) {
            sprite = sprites.get(spriteId);
        }
        return sprite;
    }

    /**
     * The model's parts drawn, loaded the first time (the resource packs are loaded by then).
     */
    private Map<String, List<ObjModel.Quad>> parts() {
        if (model == null) {
            model = ObjModel.load(modelName);
        }
        Map<String, List<ObjModel.Quad>> all = model.parts();
        return part.map(name -> Map.of(name, all.getOrDefault(name, List.of()))).orElse(all);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        TextureAtlasSprite sprite = sprite();
        parts().forEach((name, quads) -> collector.submitCustomGeometry(poseStack,
            // The hi-tech door's glass is half see-through
            name.startsWith("Glass") ? RenderTypes.entityTranslucent(sprite.atlasLocation()) : RenderTypes.entityCutout(sprite.atlasLocation()),
            (pose, buffer) -> DoorRenderer.objQuads(pose, buffer, sprite, 0xFFFFFFFF, lightCoords, quads)));
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        parts().values().forEach(quads -> quads.forEach(quad -> {
            for (float[] corner : quad.corners()) {
                output.accept(new Vector3f(corner[0], corner[1], corner[2]));
            }
        }));
    }

    /**
     * @param model the OBJ model, under models/
     * @param texture its texture, under block/
     * @param part the one part drawn, or all of them
     */
    public record Unbaked(String model, String texture, Optional<String> part) implements NoDataSpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.fieldOf("model").forGetter(Unbaked::model),
            Codec.STRING.fieldOf("texture").forGetter(Unbaked::texture),
            Codec.STRING.optionalFieldOf("part").forGetter(Unbaked::part)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public ObjItemRenderer bake(SpecialModelRenderer.BakingContext context) {
            return new ObjItemRenderer(model, part, context.sprites(),
                new SpriteId(TextureAtlas.LOCATION_BLOCKS, MalisisDoors.id("block/" + texture)));
        }
    }
}
