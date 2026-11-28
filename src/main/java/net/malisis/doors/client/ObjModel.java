package net.malisis.doors.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.malisis.doors.MalisisDoors;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * A Wavefront OBJ model split into named parts (1.12.2: MalisisModel loading an .obj), for the door renderer to move each part on its
 * own. A part is named after its object, up to the first underscore (Blender's "Door_Plane.001" is "Door").
 * <p>
 * Only positions and texture coordinates are read; faces of three vertices repeat their last one, larger faces are split in a fan.
 */
public final class ObjModel {
    /**
     * One face: four corners, each x, y, z, u, v (u and v from 0 to 1, v from the top).
     */
    public record Quad(float[][] corners) {}

    private final Map<String, List<Quad>> parts;

    private ObjModel(Map<String, List<Quad>> parts) {
        this.parts = parts;
    }

    public Map<String, List<Quad>> parts() {
        return parts;
    }

    /**
     * Reads models/[name].obj from the resource packs, or an empty model if it can't be read.
     */
    public static ObjModel load(String name) {
        Identifier id = MalisisDoors.id("models/" + name + ".obj");
        try (BufferedReader reader = Minecraft.getInstance().getResourceManager().openAsReader(id)) {
            return parse(reader);
        } catch (IOException | RuntimeException e) {
            MalisisDoors.LOGGER.error("Couldn't read the door model {}", id, e);
            return new ObjModel(Map.of());
        }
    }

    private static ObjModel parse(BufferedReader reader) throws IOException {
        List<float[]> positions = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        Map<String, List<Quad>> parts = new LinkedHashMap<>();
        List<Quad> current = parts.computeIfAbsent("", k -> new ArrayList<>());
        String line;
        while ((line = reader.readLine()) != null) {
            String[] tokens = line.trim().split("\\s+");
            switch (tokens[0]) {
                case "v" -> positions.add(new float[] { Float.parseFloat(tokens[1]), Float.parseFloat(tokens[2]), Float.parseFloat(tokens[3]) });
                case "vt" -> uvs.add(new float[] { Float.parseFloat(tokens[1]), 1 - Float.parseFloat(tokens[2]) });
                case "o", "g" -> {
                    String part = tokens.length > 1 ? tokens[1] : "";
                    int underscore = part.indexOf('_');
                    current = parts.computeIfAbsent(underscore > 0 ? part.substring(0, underscore) : part, k -> new ArrayList<>());
                }
                case "f" -> {
                    int count = tokens.length - 1;
                    float[][] vertices = new float[count][];
                    for (int i = 0; i < count; i++) {
                        String[] indices = tokens[i + 1].split("/");
                        float[] position = positions.get(index(indices[0], positions.size()));
                        float[] uv = indices.length > 1 && !indices[1].isEmpty() ? uvs.get(index(indices[1], uvs.size())) : new float[2];
                        vertices[i] = new float[] { position[0], position[1], position[2], uv[0], uv[1] };
                    }
                    // Triangles repeat their last corner; larger faces are split from their first corner
                    for (int i = 1; i + 1 < count; i += 2) {
                        float[] last = i + 2 < count ? vertices[i + 2] : vertices[i + 1];
                        current.add(new Quad(new float[][] { vertices[0], vertices[i], vertices[i + 1], last }));
                    }
                }
                default -> {
                }
            }
        }
        parts.values().removeIf(List::isEmpty);
        return new ObjModel(parts);
    }

    /**
     * An OBJ index: 1 is the first, -1 the last read so far.
     */
    private static int index(String token, int size) {
        int index = Integer.parseInt(token);
        return index < 0 ? size + index : index - 1;
    }
}
