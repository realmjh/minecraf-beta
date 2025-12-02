package com.minecraft.world;

import com.minecraft.block.Block;
import com.minecraft.block.BlockType;
import com.minecraft.entity.Player;
import com.minecraft.entity.Entity;
import org.joml.Vector3f;
import org.joml.Vector3i;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class World {

    public static final int CHUNK_SIZE = 16;
    public static final int WORLD_HEIGHT = 256;
    public static final int SEA_LEVEL = 64;

    private final long seed;
    private final WorldGenerator generator;
    private final Map<ChunkPosition, Chunk> chunks;
    private final List<Entity> entities;
    private final int renderDistance = 8;

    private float time = 0; // 0 = sunrise, 6000 = noon, 12000 = sunset, 18000 = midnight
    private float timeSpeed = 1.0f; // Normal speed

    public World(long seed) {
        this.seed = seed;
        this.generator = new WorldGenerator(seed);
        this.chunks = new ConcurrentHashMap<>();
        this.entities = new ArrayList<>();
    }

    public void init() {
        // Generate spawn area chunks
        int spawnChunkRadius = 3;
        for (int x = -spawnChunkRadius; x <= spawnChunkRadius; x++) {
            for (int z = -spawnChunkRadius; z <= spawnChunkRadius; z++) {
                loadChunk(x, z);
            }
        }
    }

    public void update(float deltaTime, Player player) {
        // Update time
        time += deltaTime * 20 * timeSpeed; // Minecraft day is 20 minutes
        if (time >= 24000) {
            time -= 24000;
        }

        // Load/unload chunks based on player position
        updateChunks(player);

        // Update entities
        for (Entity entity : entities) {
            entity.update(deltaTime, this);
        }

        // Update random block ticks
        updateRandomBlockTicks();
    }

    private void updateChunks(Player player) {
        Vector3f playerPos = player.getPosition();
        int playerChunkX = (int) Math.floor(playerPos.x / CHUNK_SIZE);
        int playerChunkZ = (int) Math.floor(playerPos.z / CHUNK_SIZE);

        // Load chunks in render distance
        for (int x = -renderDistance; x <= renderDistance; x++) {
            for (int z = -renderDistance; z <= renderDistance; z++) {
                int chunkX = playerChunkX + x;
                int chunkZ = playerChunkZ + z;
                ChunkPosition pos = new ChunkPosition(chunkX, chunkZ);

                if (!chunks.containsKey(pos)) {
                    loadChunk(chunkX, chunkZ);
                }
            }
        }

        // Unload distant chunks
        Iterator<Map.Entry<ChunkPosition, Chunk>> iterator = chunks.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ChunkPosition, Chunk> entry = iterator.next();
            ChunkPosition pos = entry.getKey();
            int dx = Math.abs(pos.x - playerChunkX);
            int dz = Math.abs(pos.z - playerChunkZ);

            if (dx > renderDistance + 5 || dz > renderDistance + 5) {  // Increased buffer to prevent unloading when looking around
                entry.getValue().cleanup();
                iterator.remove();
            }
        }
    }

    private void updateRandomBlockTicks() {
        // Random block updates for plant growth, etc.
        Random random = new Random();
        for (Chunk chunk : chunks.values()) {
            if (random.nextFloat() < 0.1f) { // 10% chance per tick
                chunk.randomTick(random);
            }
        }
    }

    public void loadChunk(int chunkX, int chunkZ) {
        ChunkPosition pos = new ChunkPosition(chunkX, chunkZ);
        if (!chunks.containsKey(pos)) {
            Chunk chunk = generator.generateChunk(chunkX, chunkZ);
            chunks.put(pos, chunk);
        }
    }

    public Chunk getChunk(int chunkX, int chunkZ) {
        ChunkPosition pos = new ChunkPosition(chunkX, chunkZ);
        return chunks.get(pos);
    }

    public Block getBlock(int x, int y, int z) {
        if (y < 0 || y >= WORLD_HEIGHT) {
            return null;
        }

        int chunkX = Math.floorDiv(x, CHUNK_SIZE);
        int chunkZ = Math.floorDiv(z, CHUNK_SIZE);
        Chunk chunk = getChunk(chunkX, chunkZ);

        if (chunk == null) {
            return null;
        }

        int localX = Math.floorMod(x, CHUNK_SIZE);
        int localZ = Math.floorMod(z, CHUNK_SIZE);

        return chunk.getBlock(localX, y, localZ);
    }

    public void setBlock(int x, int y, int z, BlockType type) {
        if (y < 0 || y >= WORLD_HEIGHT) {
            return;
        }

        int chunkX = Math.floorDiv(x, CHUNK_SIZE);
        int chunkZ = Math.floorDiv(z, CHUNK_SIZE);
        Chunk chunk = getChunk(chunkX, chunkZ);

        if (chunk == null) {
            loadChunk(chunkX, chunkZ);
            chunk = getChunk(chunkX, chunkZ);
        }

        int localX = Math.floorMod(x, CHUNK_SIZE);
        int localZ = Math.floorMod(z, CHUNK_SIZE);

        chunk.setBlock(localX, y, localZ, type);

        // Mark chunk for mesh rebuild
        chunk.setDirty(true);

        // Also mark neighboring chunks if on edge
        if (localX == 0) markChunkDirty(chunkX - 1, chunkZ);
        if (localX == CHUNK_SIZE - 1) markChunkDirty(chunkX + 1, chunkZ);
        if (localZ == 0) markChunkDirty(chunkX, chunkZ - 1);
        if (localZ == CHUNK_SIZE - 1) markChunkDirty(chunkX, chunkZ + 1);
    }

    private void markChunkDirty(int chunkX, int chunkZ) {
        Chunk chunk = getChunk(chunkX, chunkZ);
        if (chunk != null) {
            chunk.setDirty(true);
        }
    }

    public boolean isBlockSolid(int x, int y, int z) {
        Block block = getBlock(x, y, z);
        return block != null && block.isSolid();
    }

    public boolean isBlockOpaque(int x, int y, int z) {
        Block block = getBlock(x, y, z);
        return block != null && block.isOpaque();
    }

    public Vector3f getSpawnPosition() {
        // Find highest solid block at spawn
        int spawnX = 0;
        int spawnZ = 0;
        int spawnY = WORLD_HEIGHT - 1;

        // Ensure chunks are loaded at spawn
        Chunk spawnChunk = getChunk(0, 0);
        if (spawnChunk == null) {
            spawnChunk = generator.generateChunk(0, 0);
            chunks.put(new ChunkPosition(0, 0), spawnChunk);
        }

        while (spawnY > 0 && !isBlockSolid(spawnX, spawnY - 1, spawnZ)) {
            spawnY--;
        }

        // Add some height above the ground
        return new Vector3f(spawnX + 0.5f, spawnY + 2.0f, spawnZ + 0.5f);
    }

    public Collection<Chunk> getLoadedChunks() {
        return chunks.values();
    }

    public List<Entity> getEntities() {
        return entities;
    }

    public void addEntity(Entity entity) {
        entities.add(entity);
    }

    public void removeEntity(Entity entity) {
        entities.remove(entity);
    }

    public float getTime() {
        return time;
    }

    public void setTime(float time) {
        this.time = time;
    }

    public float getSunAngle() {
        return (time / 24000.0f) * 360.0f - 90.0f;
    }

    public float getSkyBrightness() {
        float angle = getSunAngle();
        float brightness = (float) Math.cos(Math.toRadians(angle));
        return Math.max(0.2f, Math.min(1.0f, brightness));
    }

    public long getSeed() {
        return seed;
    }

    public void cleanup() {
        for (Chunk chunk : chunks.values()) {
            chunk.cleanup();
        }
        chunks.clear();
    }

    private static class ChunkPosition {
        final int x;
        final int z;

        ChunkPosition(int x, int z) {
            this.x = x;
            this.z = z;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ChunkPosition that = (ChunkPosition) o;
            return x == that.x && z == that.z;
        }

        @Override
        public int hashCode() {
            return Objects.hash(x, z);
        }
    }
}