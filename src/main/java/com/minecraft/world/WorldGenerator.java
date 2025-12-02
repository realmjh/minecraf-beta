package com.minecraft.world;

import com.minecraft.block.BlockType;

import java.util.Random;

public class WorldGenerator {

    private final long seed;
    private final Random random;
    private final NoiseGenerator heightNoise;
    private final NoiseGenerator caveNoise;
    private final NoiseGenerator oreNoise;

    public WorldGenerator(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
        this.heightNoise = new NoiseGenerator(seed);
        this.caveNoise = new NoiseGenerator(seed + 1);
        this.oreNoise = new NoiseGenerator(seed + 2);
    }

    public Chunk generateChunk(int chunkX, int chunkZ) {
        Chunk chunk = new Chunk(chunkX, chunkZ);

        // Generate terrain
        generateTerrain(chunk);

        // Generate caves
        generateCaves(chunk);

        // Generate ores
        generateOres(chunk);

        // Generate structures (trees, etc.)
        generateStructures(chunk);

        return chunk;
    }

    private void generateTerrain(Chunk chunk) {
        int worldX = chunk.getWorldX();
        int worldZ = chunk.getWorldZ();

        for (int x = 0; x < World.CHUNK_SIZE; x++) {
            for (int z = 0; z < World.CHUNK_SIZE; z++) {
                int wx = worldX + x;
                int wz = worldZ + z;

                // Generate height using multiple octaves of noise
                double height = generateHeight(wx, wz);
                int terrainHeight = (int) (World.SEA_LEVEL + height * 32);

                // Place blocks
                for (int y = 0; y < World.WORLD_HEIGHT; y++) {
                    BlockType type = BlockType.AIR;

                    if (y == 0) {
                        // Bedrock at bottom
                        type = BlockType.BEDROCK;
                    } else if (y <= terrainHeight) {
                        if (y == terrainHeight) {
                            // Surface block
                            if (y >= World.SEA_LEVEL - 2) {
                                type = BlockType.GRASS;
                            } else {
                                type = BlockType.DIRT;
                            }
                        } else if (y > terrainHeight - 4) {
                            // Sub-surface
                            type = BlockType.DIRT;
                        } else {
                            // Stone layer
                            type = BlockType.STONE;
                        }
                    } else if (y <= World.SEA_LEVEL) {
                        // Water below sea level
                        type = BlockType.WATER_STATIONARY;
                    }

                    if (type != BlockType.AIR) {
                        chunk.setBlock(x, y, z, type);
                    }
                }

                // Beach generation
                if (terrainHeight <= World.SEA_LEVEL + 2 && terrainHeight >= World.SEA_LEVEL - 2) {
                    for (int y = terrainHeight - 3; y <= terrainHeight; y++) {
                        if (y > 0 && y < World.WORLD_HEIGHT) {
                            BlockType currentType = chunk.getBlockType(x, y, z);
                            if (currentType == BlockType.GRASS || currentType == BlockType.DIRT) {
                                chunk.setBlock(x, y, z, BlockType.SAND);
                            }
                        }
                    }
                }
            }
        }
    }

    private double generateHeight(int x, int z) {
        double scale = 0.01;
        double height = 0;

        // Multiple octaves for more interesting terrain
        height += heightNoise.noise(x * scale, z * scale) * 1.0;
        height += heightNoise.noise(x * scale * 2, z * scale * 2) * 0.5;
        height += heightNoise.noise(x * scale * 4, z * scale * 4) * 0.25;
        height += heightNoise.noise(x * scale * 8, z * scale * 8) * 0.125;

        // Normalize
        height = height / 1.875;

        return height;
    }

    private void generateCaves(Chunk chunk) {
        int worldX = chunk.getWorldX();
        int worldZ = chunk.getWorldZ();

        for (int x = 0; x < World.CHUNK_SIZE; x++) {
            for (int z = 0; z < World.CHUNK_SIZE; z++) {
                for (int y = 1; y < World.SEA_LEVEL - 5; y++) {
                    double wx = (worldX + x) * 0.03;
                    double wy = y * 0.03;
                    double wz = (worldZ + z) * 0.03;

                    double caveValue = caveNoise.noise3D(wx, wy, wz);

                    if (caveValue > 0.7) {
                        chunk.setBlock(x, y, z, BlockType.AIR);
                    }
                }
            }
        }
    }

    private void generateOres(Chunk chunk) {
        Random chunkRandom = new Random(seed + chunk.getX() * 341873128712L + chunk.getZ() * 132897987541L);

        // Coal ore (common, higher up)
        generateOreVein(chunk, chunkRandom, BlockType.COAL_ORE, 20, 16, 5, 128);

        // Iron ore (common, mid-level)
        generateOreVein(chunk, chunkRandom, BlockType.IRON_ORE, 15, 8, 5, 64);

        // Gold ore (rare, lower)
        generateOreVein(chunk, chunkRandom, BlockType.GOLD_ORE, 2, 8, 5, 32);

        // Diamond ore (very rare, deep)
        generateOreVein(chunk, chunkRandom, BlockType.DIAMOND_ORE, 1, 7, 5, 16);

        // Redstone ore (mid-rare, lower)
        generateOreVein(chunk, chunkRandom, BlockType.REDSTONE_ORE, 6, 7, 5, 16);

        // Lapis ore (rare, mid-level)
        generateOreVein(chunk, chunkRandom, BlockType.LAPIS_ORE, 1, 6, 5, 32);
    }

    private void generateOreVein(Chunk chunk, Random random, BlockType oreType,
                                  int veinsPerChunk, int veinSize, int minY, int maxY) {
        for (int i = 0; i < veinsPerChunk; i++) {
            int x = random.nextInt(World.CHUNK_SIZE);
            int y = minY + random.nextInt(maxY - minY);
            int z = random.nextInt(World.CHUNK_SIZE);

            for (int j = 0; j < veinSize; j++) {
                int dx = random.nextInt(3) - 1;
                int dy = random.nextInt(3) - 1;
                int dz = random.nextInt(3) - 1;

                int nx = x + dx;
                int ny = y + dy;
                int nz = z + dz;

                if (nx >= 0 && nx < World.CHUNK_SIZE &&
                    ny >= 0 && ny < World.WORLD_HEIGHT &&
                    nz >= 0 && nz < World.CHUNK_SIZE) {

                    BlockType existingType = chunk.getBlockType(nx, ny, nz);
                    if (existingType == BlockType.STONE) {
                        chunk.setBlock(nx, ny, nz, oreType);
                    }
                }
            }
        }
    }

    private void generateStructures(Chunk chunk) {
        Random chunkRandom = new Random(seed + chunk.getX() * 341873128712L + chunk.getZ() * 132897987541L);

        // Generate trees
        int treeCount = chunkRandom.nextInt(3);
        for (int i = 0; i < treeCount; i++) {
            int x = chunkRandom.nextInt(World.CHUNK_SIZE);
            int z = chunkRandom.nextInt(World.CHUNK_SIZE);

            // Find ground level
            int y = World.WORLD_HEIGHT - 1;
            while (y > 0 && chunk.getBlockType(x, y, z) == BlockType.AIR) {
                y--;
            }

            if (chunk.getBlockType(x, y, z) == BlockType.GRASS && y < World.WORLD_HEIGHT - 10) {
                generateTree(chunk, x, y + 1, z, chunkRandom);
            }
        }

        // Generate flowers and tall grass
        int plantCount = chunkRandom.nextInt(20);
        for (int i = 0; i < plantCount; i++) {
            int x = chunkRandom.nextInt(World.CHUNK_SIZE);
            int z = chunkRandom.nextInt(World.CHUNK_SIZE);

            int y = World.WORLD_HEIGHT - 1;
            while (y > 0 && chunk.getBlockType(x, y, z) == BlockType.AIR) {
                y--;
            }

            if (chunk.getBlockType(x, y, z) == BlockType.GRASS && chunk.getBlockType(x, y + 1, z) == BlockType.AIR) {
                BlockType plant = chunkRandom.nextFloat() < 0.5f ?
                    BlockType.YELLOW_FLOWER : BlockType.RED_FLOWER;
                chunk.setBlock(x, y + 1, z, plant);
            }
        }
    }

    private void generateTree(Chunk chunk, int x, int y, int z, Random random) {
        int height = 5 + random.nextInt(2);  // Trees 5-6 blocks tall (classic oak height)

        // Check space for tree
        for (int h = 0; h < height + 2; h++) {
            if (y + h >= World.WORLD_HEIGHT) return;
            BlockType type = chunk.getBlockType(x, y + h, z);
            if (type != BlockType.AIR && type != BlockType.LEAVES) return;
        }

        // Generate trunk
        for (int h = 0; h < height; h++) {
            chunk.setBlock(x, y + h, z, BlockType.WOOD_LOG);
        }

        // Classic Minecraft Oak Tree leaf pattern
        // Top layer - single leaf block
        if (y + height < World.WORLD_HEIGHT) {
            chunk.setBlock(x, y + height, z, BlockType.LEAVES);
        }

        // Second layer from top - 3x3 cross (no corners)
        int leafY = y + height - 1;
        if (leafY >= 0 && leafY < World.WORLD_HEIGHT) {
            for (int lx = -1; lx <= 1; lx++) {
                for (int lz = -1; lz <= 1; lz++) {
                    // Skip corners to make a plus shape
                    if (Math.abs(lx) == 1 && Math.abs(lz) == 1) continue;

                    int nx = x + lx;
                    int nz = z + lz;

                    if (nx >= 0 && nx < World.CHUNK_SIZE && nz >= 0 && nz < World.CHUNK_SIZE) {
                        chunk.setBlock(nx, leafY, nz, BlockType.LEAVES);
                    }
                }
            }
        }

        // Third and fourth layers - full 5x5 minus corners
        for (int layer = 2; layer <= 3; layer++) {
            leafY = y + height - layer;
            if (leafY >= 0 && leafY < World.WORLD_HEIGHT) {
                for (int lx = -2; lx <= 2; lx++) {
                    for (int lz = -2; lz <= 2; lz++) {
                        // Always skip corners for classic look
                        if (Math.abs(lx) == 2 && Math.abs(lz) == 2) continue;

                        // Skip center where trunk is
                        if (lx == 0 && lz == 0) continue;

                        int nx = x + lx;
                        int nz = z + lz;

                        if (nx >= 0 && nx < World.CHUNK_SIZE && nz >= 0 && nz < World.CHUNK_SIZE) {
                            if (chunk.getBlockType(nx, leafY, nz) == BlockType.AIR) {
                                chunk.setBlock(nx, leafY, nz, BlockType.LEAVES);
                            }
                        }
                    }
                }
            }
        }

        // Bottom layer - 3x3 (sometimes with gaps)
        leafY = y + height - 4;
        if (leafY >= 0 && leafY < World.WORLD_HEIGHT && leafY > y) {
            for (int lx = -1; lx <= 1; lx++) {
                for (int lz = -1; lz <= 1; lz++) {
                    // Skip center where trunk is
                    if (lx == 0 && lz == 0) continue;

                    // Randomly skip some blocks for variation
                    if (random.nextFloat() < 0.1f) continue;

                    int nx = x + lx;
                    int nz = z + lz;

                    if (nx >= 0 && nx < World.CHUNK_SIZE && nz >= 0 && nz < World.CHUNK_SIZE) {
                        if (chunk.getBlockType(nx, leafY, nz) == BlockType.AIR) {
                            chunk.setBlock(nx, leafY, nz, BlockType.LEAVES);
                        }
                    }
                }
            }
        }
    }
}