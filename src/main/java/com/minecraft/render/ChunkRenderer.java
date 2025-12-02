package com.minecraft.render;

import com.minecraft.block.Block;
import com.minecraft.block.BlockType;
import com.minecraft.world.Chunk;
import com.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class ChunkRenderer {

    private final TextureAtlas textureAtlas;

    public ChunkRenderer(TextureAtlas textureAtlas) {
        this.textureAtlas = textureAtlas;
    }

    public ChunkMesh buildChunkMesh(Chunk chunk, World world) {
        List<Float> vertices = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();

        for (int x = 0; x < World.CHUNK_SIZE; x++) {
            for (int y = 0; y < World.WORLD_HEIGHT; y++) {
                for (int z = 0; z < World.CHUNK_SIZE; z++) {
                    Block block = chunk.getBlock(x, y, z);
                    if (block == null || block.getType() == BlockType.AIR) {
                        continue;
                    }

                    int worldX = chunk.getWorldX() + x;
                    int worldZ = chunk.getWorldZ() + z;

                    // Special rendering for non-solid decorative blocks
                    BlockType type = block.getType();
                    if (type == BlockType.TORCH || type == BlockType.YELLOW_FLOWER ||
                        type == BlockType.RED_FLOWER || type == BlockType.SAPLING ||
                        type == BlockType.BROWN_MUSHROOM || type == BlockType.RED_MUSHROOM) {
                        addCrossBillboard(vertices, indices, x, y, z, type);
                    } else {
                        // Normal block rendering - check each face visibility
                        if (y >= World.WORLD_HEIGHT - 1 || !world.isBlockSolid(worldX, y + 1, worldZ)) {
                            addFace(vertices, indices, x, y, z, block.getType(), BlockType.BlockFace.TOP);
                        }
                        if (y <= 0 || !world.isBlockSolid(worldX, y - 1, worldZ)) {
                            addFace(vertices, indices, x, y, z, block.getType(), BlockType.BlockFace.BOTTOM);
                        }
                        if (!world.isBlockSolid(worldX, y, worldZ - 1)) {
                            addFace(vertices, indices, x, y, z, block.getType(), BlockType.BlockFace.NORTH);
                        }
                        if (!world.isBlockSolid(worldX, y, worldZ + 1)) {
                            addFace(vertices, indices, x, y, z, block.getType(), BlockType.BlockFace.SOUTH);
                        }
                        if (!world.isBlockSolid(worldX + 1, y, worldZ)) {
                            addFace(vertices, indices, x, y, z, block.getType(), BlockType.BlockFace.EAST);
                        }
                        if (!world.isBlockSolid(worldX - 1, y, worldZ)) {
                            addFace(vertices, indices, x, y, z, block.getType(), BlockType.BlockFace.WEST);
                        }
                    }
                }
            }
        }

        // Convert lists to arrays
        float[] vertexArray = new float[vertices.size()];
        for (int i = 0; i < vertices.size(); i++) {
            vertexArray[i] = vertices.get(i);
        }

        int[] indexArray = new int[indices.size()];
        for (int i = 0; i < indices.size(); i++) {
            indexArray[i] = indices.get(i);
        }

        return new ChunkMesh(vertexArray, indexArray);
    }

    private void addFace(List<Float> vertices, List<Integer> indices,
                         int x, int y, int z, BlockType blockType, BlockType.BlockFace face) {

        int vertexIndex = vertices.size() / 10;  // Changed to 10 for extra color tint attribute

        // Get texture coordinates for this face
        String textureName = blockType.getTextureName(face);
        float[] uvs = textureAtlas.getUVs(textureName);
        float u1 = uvs[0], v1 = uvs[1], u2 = uvs[2], v2 = uvs[3];

        // Calculate lighting - brightened for better visibility
        float light = 1.0f;
        switch (face) {
            case TOP: light = 1.0f; break;
            case BOTTOM: light = 0.7f; break;  // Increased from 0.5
            case NORTH:
            case SOUTH: light = 0.9f; break;   // Increased from 0.8
            case EAST:
            case WEST: light = 0.8f; break;    // Increased from 0.6
        }

        // Add color tint for grass and leaf blocks
        float colorTint = 0.0f; // 0.0 = no tint, 1.0 = grass tint, 2.0 = leaf tint
        if (blockType == BlockType.GRASS && face == BlockType.BlockFace.TOP) {
            colorTint = 1.0f;  // Apply grass green tint to grass top
        } else if (blockType == BlockType.LEAVES) {
            colorTint = 2.0f;  // Apply leaf green tint to all leaf faces
        } else {
            colorTint = 0.0f;  // No tint for other blocks/faces
        }

        // Add vertices based on face
        switch (face) {
            case TOP:
                // Top face (y+)
                addVertex(vertices, x, y + 1, z, u1, v1, 0, 1, 0, light, colorTint);
                addVertex(vertices, x + 1, y + 1, z, u2, v1, 0, 1, 0, light, colorTint);
                addVertex(vertices, x + 1, y + 1, z + 1, u2, v2, 0, 1, 0, light, colorTint);
                addVertex(vertices, x, y + 1, z + 1, u1, v2, 0, 1, 0, light, colorTint);
                break;
            case BOTTOM:
                // Bottom face (y-)
                addVertex(vertices, x, y, z + 1, u1, v1, 0, -1, 0, light, colorTint);
                addVertex(vertices, x + 1, y, z + 1, u2, v1, 0, -1, 0, light, colorTint);
                addVertex(vertices, x + 1, y, z, u2, v2, 0, -1, 0, light, colorTint);
                addVertex(vertices, x, y, z, u1, v2, 0, -1, 0, light, colorTint);
                break;
            case NORTH:
                // North face (z-)
                addVertex(vertices, x, y, z, u1, v2, 0, 0, -1, light, colorTint);
                addVertex(vertices, x + 1, y, z, u2, v2, 0, 0, -1, light, colorTint);
                addVertex(vertices, x + 1, y + 1, z, u2, v1, 0, 0, -1, light, colorTint);
                addVertex(vertices, x, y + 1, z, u1, v1, 0, 0, -1, light, colorTint);
                break;
            case SOUTH:
                // South face (z+)
                addVertex(vertices, x + 1, y, z + 1, u1, v2, 0, 0, 1, light, colorTint);
                addVertex(vertices, x, y, z + 1, u2, v2, 0, 0, 1, light, colorTint);
                addVertex(vertices, x, y + 1, z + 1, u2, v1, 0, 0, 1, light, colorTint);
                addVertex(vertices, x + 1, y + 1, z + 1, u1, v1, 0, 0, 1, light, colorTint);
                break;
            case EAST:
                // East face (x+)
                addVertex(vertices, x + 1, y, z, u1, v2, 1, 0, 0, light, colorTint);
                addVertex(vertices, x + 1, y, z + 1, u2, v2, 1, 0, 0, light, colorTint);
                addVertex(vertices, x + 1, y + 1, z + 1, u2, v1, 1, 0, 0, light, colorTint);
                addVertex(vertices, x + 1, y + 1, z, u1, v1, 1, 0, 0, light, colorTint);
                break;
            case WEST:
                // West face (x-)
                addVertex(vertices, x, y, z + 1, u1, v2, -1, 0, 0, light, colorTint);
                addVertex(vertices, x, y, z, u2, v2, -1, 0, 0, light, colorTint);
                addVertex(vertices, x, y + 1, z, u2, v1, -1, 0, 0, light, colorTint);
                addVertex(vertices, x, y + 1, z + 1, u1, v1, -1, 0, 0, light, colorTint);
                break;
        }

        // Add indices for two triangles
        indices.add(vertexIndex);
        indices.add(vertexIndex + 1);
        indices.add(vertexIndex + 2);
        indices.add(vertexIndex);
        indices.add(vertexIndex + 2);
        indices.add(vertexIndex + 3);
    }

    private void addVertex(List<Float> vertices, float x, float y, float z,
                          float u, float v, float nx, float ny, float nz, float light, float colorTint) {
        vertices.add(x);
        vertices.add(y);
        vertices.add(z);
        vertices.add(u);
        vertices.add(v);
        vertices.add(nx);
        vertices.add(ny);
        vertices.add(nz);
        vertices.add(light);
        vertices.add(colorTint);  // Add color tint as the 10th vertex attribute
    }

    private void addCrossBillboard(List<Float> vertices, List<Integer> indices, int x, int y, int z, BlockType type) {
        int vertexIndex = vertices.size() / 10;

        // Get texture for the decorative block
        String textureName = getBlockTextureName(type);
        float[] uvs = textureAtlas.getUVs(textureName);
        if (uvs == null) {
            // Fallback texture
            uvs = textureAtlas.getUVs("stone");
        }
        float u1 = uvs[0], v1 = uvs[1], u2 = uvs[2], v2 = uvs[3];

        // Different sizes for different decorative blocks
        float offset, height;
        if (type == BlockType.TORCH) {
            offset = 0.4375f; // 7/16 - torch is thinner
            height = 0.625f;  // 10/16 - torch is shorter
        } else {
            offset = 0.25f;   // Flowers and plants are wider
            height = 1.0f;    // Full height for plants
        }

        // Full brightness for torches
        float light = 1.0f;
        float colorTint = 0.0f;

        // Add two crossed quads for billboard effect
        // First diagonal (NW to SE)
        addVertex(vertices, x + offset, y, z + offset, u1, v2, 0, 0, 1, light, colorTint);
        addVertex(vertices, x + (1 - offset), y, z + (1 - offset), u2, v2, 0, 0, 1, light, colorTint);
        addVertex(vertices, x + (1 - offset), y + height, z + (1 - offset), u2, v1, 0, 0, 1, light, colorTint);
        addVertex(vertices, x + offset, y + height, z + offset, u1, v1, 0, 0, 1, light, colorTint);

        indices.add(vertexIndex);
        indices.add(vertexIndex + 1);
        indices.add(vertexIndex + 2);
        indices.add(vertexIndex);
        indices.add(vertexIndex + 2);
        indices.add(vertexIndex + 3);

        // Second diagonal (NE to SW)
        vertexIndex += 4;
        addVertex(vertices, x + (1 - offset), y, z + offset, u1, v2, 0, 0, 1, light, colorTint);
        addVertex(vertices, x + offset, y, z + (1 - offset), u2, v2, 0, 0, 1, light, colorTint);
        addVertex(vertices, x + offset, y + height, z + (1 - offset), u2, v1, 0, 0, 1, light, colorTint);
        addVertex(vertices, x + (1 - offset), y + height, z + offset, u1, v1, 0, 0, 1, light, colorTint);

        indices.add(vertexIndex);
        indices.add(vertexIndex + 1);
        indices.add(vertexIndex + 2);
        indices.add(vertexIndex);
        indices.add(vertexIndex + 2);
        indices.add(vertexIndex + 3);
    }

    private String getBlockTextureName(BlockType type) {
        switch (type) {
            case TORCH: return "torch";
            case YELLOW_FLOWER: return "flower_dandelion";
            case RED_FLOWER: return "flower_rose";
            case SAPLING: return "sapling_oak";
            case BROWN_MUSHROOM: return "mushroom_brown";
            case RED_MUSHROOM: return "mushroom_red";
            default: return "stone";
        }
    }

    public void cleanup() {
        // Nothing to clean up
    }
}