package net.malisis.doors.vanilla;

import java.util.ArrayDeque;
import java.util.Map;
import java.util.Queue;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Gives the vanilla doors, trapdoors and fence gates already in a world their door block entity: vanilla doesn't make block entities
 * for blocks placed before the mod (or by world generation), and without one they would be invisible. Chunks are checked once
 * loaded, on the next server tick, and the doors found are sent to the players watching them.
 */
public final class VanillaDoorChunks {
    private static final Map<ServerLevel, Queue<ChunkPos>> LOADED = new WeakHashMap<>();

    private VanillaDoorChunks() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(VanillaDoorChunks::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(VanillaDoorChunks::onLevelTick);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            synchronized (LOADED) {
                LOADED.computeIfAbsent(level, l -> new ArrayDeque<>()).add(event.getChunk().getPos());
            }
        }
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Queue<ChunkPos> chunks;
        synchronized (LOADED) {
            chunks = LOADED.remove(level);
        }
        if (chunks == null) {
            return;
        }
        for (ChunkPos pos : chunks) {
            if (level.hasChunk(pos.x(), pos.z())) {
                addDoors(level, level.getChunk(pos.x(), pos.z()));
            }
        }
    }

    private static void addDoors(ServerLevel level, LevelChunk chunk) {
        LevelChunkSection[] sections = chunk.getSections();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int index = 0; index < sections.length; index++) {
            LevelChunkSection section = sections[index];
            // The palette tells cheaply whether a section can have one
            if (section.hasOnlyAir() || !section.maybeHas(VanillaDoors::holdsDoor)) {
                continue;
            }
            int minY = level.getSectionYFromSectionIndex(index) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState blockState = section.getBlockState(x, y, z);
                        if (!VanillaDoors.holdsDoor(blockState)) {
                            continue;
                        }
                        pos.set(chunk.getPos().getMinBlockX() + x, minY + y, chunk.getPos().getMinBlockZ() + z);
                        if (chunk.getBlockEntities().containsKey(pos)) {
                            continue;
                        }
                        BlockPos door = pos.immutable();
                        if (chunk.getBlockEntity(door, LevelChunk.EntityCreationType.IMMEDIATE) != null) {
                            level.sendBlockUpdated(door, blockState, blockState, Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
    }
}
