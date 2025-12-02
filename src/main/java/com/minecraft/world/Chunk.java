package com.minecraft.world;

import com.minecraft.block.Block;
import com.minecraft.block.BlockType;
import com.minecraft.render.ChunkMesh;

import java.util.Random;

public class Chunk {

    private final int x;
    private final int z;
    private final Block[][][] blocks;
    private ChunkMesh mesh;
    private boolean dirty = true;
    private boolean empty = false;

    public Chunk(int x, int z) {
        this.x = x;
        this.z = z;
        this.blocks = new Block[World.CHUNK_SIZE][World.WORLD_HEIGHT][World.CHUNK_SIZE];
    }

    public void setBlock(int x, int y, int z, BlockType type) {
        if (x < 0 || x >= World.CHUNK_SIZE ||
            y < 0 || y >= World.WORLD_HEIGHT ||
            z < 0 || z >= World.CHUNK_SIZE) {
            return;
        }

        if (type == BlockType.AIR) {
            blocks[x][y][z] = null;
        } else {
            blocks[x][y][z] = new Block(type,
                this.x * World.CHUNK_SIZE + x,
                y,
                this.z * World.CHUNK_SIZE + z);
        }

        dirty = true;
    }

    public Block getBlock(int x, int y, int z) {
        if (x < 0 || x >= World.CHUNK_SIZE ||
            y < 0 || y >= World.WORLD_HEIGHT ||
            z < 0 || z >= World.CHUNK_SIZE) {
            return null;
        }

        return blocks[x][y][z];
    }

    public BlockType getBlockType(int x, int y, int z) {
        Block block = getBlock(x, y, z);
        return block != null ? block.getType() : BlockType.AIR;
    }

    public void randomTick(Random random) {
        // Select random block for update
        int x = random.nextInt(World.CHUNK_SIZE);
        int y = random.nextInt(World.WORLD_HEIGHT);
        int z = random.nextInt(World.CHUNK_SIZE);

        Block block = getBlock(x, y, z);
        if (block != null) {
            BlockType type = block.getType();

            // Handle block-specific updates
            switch (type) {
                case GRASS:
                    // Spread grass to nearby dirt blocks
                    spreadGrass(x, y, z, random);
                    break;
                case SAPLING:
                    // Grow trees
                    if (random.nextFloat() < 0.01f) { // 1% chance
                        growTree(x, y, z);
                    }
                    break;
                case LEAVES:
                    // Decay leaves without nearby wood
                    checkLeafDecay(x, y, z);
                    break;
                case WATER:
                case LAVA:
                    // Handle fluid flow
                    updateFluid(x, y, z, type);
                    break;
            }
        }
    }

    private void spreadGrass(int x, int y, int z, Random random) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;

                    int nx = x + dx;
                    int ny = y + dy;
                    int nz = z + dz;

                    if (getBlockType(nx, ny, nz) == BlockType.DIRT) {
                        if (random.nextFloat() < 0.05f) { // 5% chance
                            setBlock(nx, ny, nz, BlockType.GRASS);
                        }
                    }
                }
            }
        }
    }

    private void growTree(int x, int y, int z) {
        // Simple tree generation
        setBlock(x, y, z, BlockType.WOOD_LOG);

        int height = 4 + new Random().nextInt(3);
        for (int h = 0; h < height; h++) {
            setBlock(x, y + h, z, BlockType.WOOD_LOG);
        }

        // Add leaves
        for (int lx = -2; lx <= 2; lx++) {
            for (int lz = -2; lz <= 2; lz++) {
                for (int ly = height - 2; ly <= height + 1; ly++) {
                    if (Math.abs(lx) == 2 && Math.abs(lz) == 2 && ly == height - 2) continue;
                    if (lx == 0 && lz == 0 && ly <= height) continue;

                    BlockType existingType = getBlockType(x + lx, y + ly, z + lz);
                    if (existingType == BlockType.AIR) {
                        setBlock(x + lx, y + ly, z + lz, BlockType.LEAVES);
                    }
                }
            }
        }
    }

    private void checkLeafDecay(int x, int y, int z) {
        // Check if there's wood nearby
        boolean hasWoodNearby = false;
        int searchRadius = 4;

        for (int dx = -searchRadius; dx <= searchRadius && !hasWoodNearby; dx++) {
            for (int dy = -searchRadius; dy <= searchRadius && !hasWoodNearby; dy++) {
                for (int dz = -searchRadius; dz <= searchRadius && !hasWoodNearby; dz++) {
                    BlockType type = getBlockType(x + dx, y + dy, z + dz);
                    if (type == BlockType.WOOD_LOG) {
                        hasWoodNearby = true;
                    }
                }
            }
        }

        if (!hasWoodNearby) {
            setBlock(x, y, z, BlockType.AIR);
        }
    }

    private void updateFluid(int x, int y, int z, BlockType fluidType) {
        // Simple fluid flow logic
        // Check below
        if (getBlockType(x, y - 1, z) == BlockType.AIR) {
            setBlock(x, y - 1, z, fluidType);
        } else {
            // Spread horizontally
            for (int dx = -1; dx <= 1; dx += 2) {
                if (getBlockType(x + dx, y, z) == BlockType.AIR) {
                    setBlock(x + dx, y, z, fluidType);
                }
            }
            for (int dz = -1; dz <= 1; dz += 2) {
                if (getBlockType(x, y, z + dz) == BlockType.AIR) {
                    setBlock(x, y, z + dz, fluidType);
                }
            }
        }
    }

    public ChunkMesh getMesh() {
        return mesh;
    }

    public void setMesh(ChunkMesh mesh) {
        this.mesh = mesh;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void setDirty(boolean dirty) {
        this.dirty = dirty;
    }

    public boolean isEmpty() {
        return empty;
    }

    public void setEmpty(boolean empty) {
        this.empty = empty;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

    public int getWorldX() {
        return x * World.CHUNK_SIZE;
    }

    public int getWorldZ() {
        return z * World.CHUNK_SIZE;
    }

    public void cleanup() {
        if (mesh != null) {
            mesh.cleanup();
        }
    }
}