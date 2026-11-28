package net.malisis.doors.client;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.malisis.doors.MalisisDoors;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Door textures made when the atlas is built, from the resource packs' own textures (1.12.2: PlanksDoorIcon and StretchedDoorIcon).
 * A pack can still provide such a texture itself: the made one is then left out.
 */
public final class DoorTextureSources {
    /** The most pixels per block, so high resolution packs don't make huge textures. */
    private static final int MAX_BLOCK_SIZE = 256;
    /** How much darker than the door's plain wood a pixel must be to darken the planks. */
    private static final float DARK_DETAIL = 0.85F;

    private DoorTextureSources() {}

    /**
     * A 3x3 door's pattern in another wood: drawn with the planks texture (turned upright, one tile per block), with the windows
     * and dark details (frame, handles) of the door texture.
     */
    public record PlanksDoor(Identifier door, Identifier planks, Identifier output) implements SpriteSource {
        public static final MapCodec<PlanksDoor> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("door").forGetter(PlanksDoor::door),
                Identifier.CODEC.fieldOf("planks").forGetter(PlanksDoor::planks),
                Identifier.CODEC.fieldOf("output").forGetter(PlanksDoor::output))
            .apply(instance, PlanksDoor::new));

        @Override
        public void run(ResourceManager resourceManager, Output output) {
            if (providedByPack(resourceManager, output())) {
                return;
            }
            output.add(output(), loader -> make(resourceManager, output(), () -> planksDoor(read(resourceManager, door), read(resourceManager, planks))));
        }

        @Override
        public MapCodec<? extends SpriteSource> codec() {
            return MAP_CODEC;
        }
    }

    /**
     * The vanilla door of a wood stretched to 3x3: each half of the 3x3 door is the vanilla door (upper over lower) scaled by 1.5, the
     * right half mirrored so the handles meet in the middle. With only the vanilla textures, the mod's own 3x3 door is used instead.
     */
    public record StretchedDoor(Identifier upper, Identifier lower, Identifier fallback, Identifier output) implements SpriteSource {
        public static final MapCodec<StretchedDoor> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("upper").forGetter(StretchedDoor::upper),
                Identifier.CODEC.fieldOf("lower").forGetter(StretchedDoor::lower),
                Identifier.CODEC.fieldOf("fallback").forGetter(StretchedDoor::fallback),
                Identifier.CODEC.fieldOf("output").forGetter(StretchedDoor::output))
            .apply(instance, StretchedDoor::new));

        @Override
        public void run(ResourceManager resourceManager, Output output) {
            if (providedByPack(resourceManager, output())) {
                return;
            }
            output.add(output(), loader -> make(resourceManager, output(), () -> {
                boolean vanillaOnly = fromVanilla(resourceManager, upper) && fromVanilla(resourceManager, lower);
                return vanillaOnly ? read(resourceManager, fallback) : stretched(read(resourceManager, upper), read(resourceManager, lower));
            }));
        }

        @Override
        public MapCodec<? extends SpriteSource> codec() {
            return MAP_CODEC;
        }
    }

    @FunctionalInterface
    private interface ImageMaker {
        NativeImage make() throws IOException;
    }

    @Nullable
    private static SpriteContents make(ResourceManager resourceManager, Identifier id, ImageMaker maker) {
        try {
            NativeImage image = maker.make();
            return new SpriteContents(id, new FrameSize(image.getWidth(), image.getHeight()), image);
        } catch (IOException | RuntimeException e) {
            MalisisDoors.LOGGER.error("Couldn't make the door texture {}", id, e);
            return null;
        }
    }

    private static Identifier file(Identifier texture) {
        return SpriteSource.TEXTURE_ID_CONVERTER.idToFile(texture);
    }

    private static boolean providedByPack(ResourceManager resourceManager, Identifier texture) {
        return resourceManager.getResource(file(texture)).isPresent();
    }

    private static boolean fromVanilla(ResourceManager resourceManager, Identifier texture) {
        Optional<Resource> resource = resourceManager.getResource(file(texture));
        return resource.isEmpty() || "vanilla".equals(resource.get().sourcePackId());
    }

    private static NativeImage read(ResourceManager resourceManager, Identifier texture) throws IOException {
        Resource resource = resourceManager.getResource(file(texture)).orElseThrow(() -> new IOException("Missing texture " + texture));
        try (InputStream stream = resource.open()) {
            return NativeImage.read(stream);
        }
    }

    //#region Images

    private static NativeImage planksDoor(NativeImage door, NativeImage planks) {
        try (door; planks) {
            int doorWidth = door.getWidth(), doorHeight = door.getHeight();
            // First frame only, for animated planks
            int planksSize = Math.min(planks.getWidth(), planks.getHeight());
            // The door is 3 blocks wide, each drawn at the planks resolution
            int doorBlock = doorWidth / 3;
            int block = Math.max(doorBlock, Math.min(planksSize, MAX_BLOCK_SIZE));
            int width = doorWidth * block / doorBlock, height = doorHeight * block / doorBlock;
            float middle = middleLuminance(door);
            NativeImage image = new NativeImage(width, height, true);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int doorColor = door.getPixel(x * doorWidth / width, y * doorHeight / height);
                    // Windows
                    if ((doorColor >>> 24) <= 128) {
                        continue;
                    }
                    // Planks turned upright, so the grain follows the door boards
                    int u = (y % block) * planksSize / block;
                    int v = planksSize - 1 - (x % block) * planksSize / block;
                    int planksColor = planks.getPixel(u, v);
                    // The door's dark details only (frame lines, handles): its highlights and small variations would show as light streaks
                    float shade = Math.max(0.35F, Math.min(1, luminance(doorColor) / middle));
                    shade = shade > DARK_DETAIL ? 1 : shade / DARK_DETAIL;
                    image.setPixel(x, y, 0xFF000000 | shade(planksColor >> 16, shade) << 16 | shade(planksColor >> 8, shade) << 8 | shade(planksColor, shade));
                }
            }
            return image;
        }
    }

    private static NativeImage stretched(NativeImage upper, NativeImage lower) {
        try (upper; lower) {
            // Each block drawn at the door's resolution
            int size = Math.max(upper.getWidth(), lower.getWidth());
            int half = size * 3 / 2, height = size * 3;
            NativeImage image = new NativeImage(half * 2, height, true);
            for (int y = 0; y < height; y++) {
                // Upper on the top half, lower on the bottom half (first frame only, for animated doors)
                NativeImage door = y < height / 2 ? upper : lower;
                int w = door.getWidth();
                int v = (y % (height / 2)) * w / (height / 2);
                for (int x = 0; x < half * 2; x++) {
                    int doorX = x < half ? x : half * 2 - 1 - x;
                    image.setPixel(x, y, door.getPixel(doorX * w / half, v));
                }
            }
            return image;
        }
    }

    /** The median luminance of the opaque pixels: the door's plain wood, neither shaded nor highlighted. */
    private static float middleLuminance(NativeImage image) {
        double[] lum = new double[image.getWidth() * image.getHeight()];
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getPixel(x, y);
                if ((argb >>> 24) > 128) {
                    lum[count++] = luminance(argb);
                }
            }
        }
        if (count == 0) {
            return 1;
        }
        double[] sorted = Arrays.copyOf(lum, count);
        Arrays.sort(sorted);
        return Math.max(1, (float) sorted[count / 2]);
    }

    private static int shade(int channel, float shade) {
        return Math.min(255, (int) ((channel & 0xFF) * shade));
    }

    private static float luminance(int argb) {
        return 0.299F * ((argb >> 16) & 0xFF) + 0.587F * ((argb >> 8) & 0xFF) + 0.114F * (argb & 0xFF);
    }

    //#end Images
}
