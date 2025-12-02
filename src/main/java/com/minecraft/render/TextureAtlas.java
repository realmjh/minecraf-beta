package com.minecraft.render;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

public class TextureAtlas {

    private int textureId;
    private Map<String, float[]> textureCoordinates;
    private int atlasWidth = 512;
    private int atlasHeight = 512;
    private int textureSize = 16;

    public TextureAtlas() {
        textureCoordinates = new HashMap<>();
    }

    public void loadTextures() {
        // Try to load real textures first
        if (!loadRealTextures()) {
            // Fall back to generated textures if loading fails
            generateSimpleAtlas();
        }

        // Map texture names to UV coordinates
        mapTextureCoordinates();
    }

    private boolean loadRealTextures() {
        // Load textures in the exact order they will be mapped
        String[] textureNames = {
            // Row 0 (y=0)
            "stone.png",        // 0,0
            "grass_top.png",    // 1,0
            "dirt.png",         // 2,0
            "cobblestone.png",  // 3,0
            "planks_oak.png",   // 4,0
            "log_oak.png",      // 5,0
            "log_oak_top.png",  // 6,0
            "leaves_oak.png",   // 7,0 - Fixed: leaves texture, not glass
            "sand.png",         // 8,0
            "water_still.png",  // 9,0
            "lava_still.png",   // 10,0
            "iron_ore.png",     // 11,0
            "gold_ore.png",     // 12,0
            "diamond_ore.png",  // 13,0
            "coal_ore.png",     // 14,0
            "grass_side.png",   // 15,0 - grass_side texture
            // Row 1 (y=1)
            "bedrock.png",      // 0,1
            "gravel.png",       // 1,1
            "glass.png"         // 2,1 - moved glass here
        };

        // Create atlas buffer
        ByteBuffer atlasBuffer = MemoryUtil.memAlloc(atlasWidth * atlasHeight * 4);

        int texPerRow = atlasWidth / textureSize;
        int currentX = 0;
        int currentY = 0;

        for (String textureName : textureNames) {
            String path = "/Users/VoidofUnknown/Desktop/minecraf/src/main/resources/textures/blocks/" + textureName;

            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer w = stack.mallocInt(1);
                IntBuffer h = stack.mallocInt(1);
                IntBuffer channels = stack.mallocInt(1);

                STBImage.stbi_set_flip_vertically_on_load(false);
                ByteBuffer imageBuffer = STBImage.stbi_load(path, w, h, channels, 4);

                if (imageBuffer != null) {
                    int width = w.get();
                    int height = h.get();

                    // Copy texture to atlas at current position
                    for (int y = 0; y < Math.min(height, textureSize); y++) {
                        for (int x = 0; x < Math.min(width, textureSize); x++) {
                            int srcIdx = (y * width + x) * 4;
                            int dstIdx = ((currentY * textureSize + y) * atlasWidth + (currentX * textureSize + x)) * 4;

                            if (srcIdx < imageBuffer.capacity() - 3 && dstIdx < atlasBuffer.capacity() - 3) {
                                atlasBuffer.put(dstIdx, imageBuffer.get(srcIdx));         // R
                                atlasBuffer.put(dstIdx + 1, imageBuffer.get(srcIdx + 1)); // G
                                atlasBuffer.put(dstIdx + 2, imageBuffer.get(srcIdx + 2)); // B
                                atlasBuffer.put(dstIdx + 3, imageBuffer.get(srcIdx + 3)); // A
                            }
                        }
                    }

                    STBImage.stbi_image_free(imageBuffer);

                    // Move to next position in atlas
                    currentX++;
                    if (currentX >= texPerRow) {
                        currentX = 0;
                        currentY++;
                    }
                }
            } catch (Exception e) {
                System.err.println("Failed to load texture: " + textureName);
            }
        }

        // Create OpenGL texture from atlas
        textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);

        atlasBuffer.position(0);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, atlasWidth, atlasHeight, 0, GL_RGBA, GL_UNSIGNED_BYTE, atlasBuffer);

        // Set texture parameters
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

        glBindTexture(GL_TEXTURE_2D, 0);
        MemoryUtil.memFree(atlasBuffer);

        System.out.println("Successfully loaded real textures!");
        return true;
    }

    private void generateSimpleAtlas() {
        // Create texture
        textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);

        // Create a simple texture atlas with colored blocks
        ByteBuffer buffer = ByteBuffer.allocateDirect(atlasWidth * atlasHeight * 4);

        // Generate simple textures for different block types
        for (int i = 0; i < atlasWidth * atlasHeight * 4; i += 4) {
            // Create a checkerboard pattern
            int x = (i / 4) % atlasWidth;
            int y = (i / 4) / atlasWidth;
            int tx = x / textureSize;
            int ty = y / textureSize;
            int px = x % textureSize;
            int py = y % textureSize;

            // Different colors for different texture slots
            int textureIndex = ty * (atlasWidth / textureSize) + tx;
            byte r = (byte) 128, g = (byte) 128, b = (byte) 128, a = (byte) 255;

            switch (textureIndex % 16) {
                case 0: // Stone
                    r = (byte) 160; g = (byte) 160; b = (byte) 160;
                    break;
                case 1: // Grass top
                    r = (byte) 120; g = (byte) 220; b = (byte) 120;
                    break;
                case 2: // Dirt
                    r = (byte) 164; g = (byte) 126; b = (byte) 97;
                    break;
                case 3: // Cobblestone
                    r = (byte) 140; g = (byte) 140; b = (byte) 140;
                    break;
                case 4: // Wood planks
                    r = (byte) 186; g = (byte) 157; b = (byte) 108;
                    break;
                case 5: // Wood log
                    r = (byte) 116; g = (byte) 81; b = (byte) 58;
                    break;
                case 6: // Leaves
                    r = (byte) 84; g = (byte) 165; b = (byte) 70;
                    break;
                case 7: // Glass
                    r = (byte) 220; g = (byte) 240; b = (byte) 255; a = (byte) 100;
                    break;
                case 8: // Sand
                    r = (byte) 239; g = (byte) 227; b = (byte) 183;
                    break;
                case 9: // Water
                    r = (byte) 84; g = (byte) 184; b = (byte) 243; a = (byte) 180;
                    break;
                case 10: // Lava
                    r = (byte) 255; g = (byte) 130; b = (byte) 20;
                    break;
                case 11: // Iron ore
                    r = (byte) 166; g = (byte) 160; b = (byte) 157;
                    break;
                case 12: // Gold ore
                    r = (byte) 255; g = (byte) 248; b = (byte) 107;
                    break;
                case 13: // Diamond ore
                    r = (byte) 159; g = (byte) 242; b = (byte) 255;
                    break;
                case 14: // Coal ore
                    r = (byte) 100; g = (byte) 100; b = (byte) 100;
                    break;
                case 15: // Grass side
                    r = (byte) 147; g = (byte) 169; b = (byte) 99;
                    break;
            }

            // Add subtle texture variation for some blocks
            if (textureIndex % 16 == 0 || textureIndex % 16 == 3) { // Stone and cobblestone
                if ((px + py) % 2 == 0) {
                    r = (byte) Math.max(0, r - 10);
                    g = (byte) Math.max(0, g - 10);
                    b = (byte) Math.max(0, b - 10);
                }
            } else if (textureIndex % 16 == 2) { // Dirt - add some noise
                if ((px * py) % 3 == 0) {
                    r = (byte) Math.max(0, r - 15);
                    g = (byte) Math.max(0, g - 15);
                    b = (byte) Math.max(0, b - 15);
                }
            }

            buffer.put(r);
            buffer.put(g);
            buffer.put(b);
            buffer.put(a);
        }

        buffer.flip();

        // Upload texture
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, atlasWidth, atlasHeight, 0, GL_RGBA, GL_UNSIGNED_BYTE, buffer);

        // Set texture parameters - use CLAMP to avoid wrapping issues
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private void mapTextureCoordinates() {
        int texPerRow = atlasWidth / textureSize;
        float uvSize = 1.0f / texPerRow;

        // Map block textures to atlas positions - matching loaded order
        addTextureMapping("stone", 0, 0);
        addTextureMapping("grass_top", 1, 0);
        addTextureMapping("dirt", 2, 0);
        addTextureMapping("cobblestone", 3, 0);
        addTextureMapping("planks_oak", 4, 0);
        addTextureMapping("log_oak", 5, 0);
        addTextureMapping("log_oak_top", 6, 0);
        addTextureMapping("leaves_oak", 7, 0);   // Fixed: leaves now at position 7
        addTextureMapping("sand", 8, 0);
        addTextureMapping("water_still", 9, 0);
        addTextureMapping("lava_still", 10, 0);
        addTextureMapping("iron_ore", 11, 0);
        addTextureMapping("gold_ore", 12, 0);
        addTextureMapping("diamond_ore", 13, 0);
        addTextureMapping("coal_ore", 14, 0);
        addTextureMapping("grass_side", 15, 0);

        // Additional mappings
        addTextureMapping("bedrock", 0, 1);
        addTextureMapping("gravel", 1, 1);
        addTextureMapping("glass", 2, 1);  // Fixed: glass now at position 2,1
        addTextureMapping("wool_colored_white", 3, 1);
        addTextureMapping("brick", 3, 1);
        addTextureMapping("tnt_top", 4, 1);
        addTextureMapping("tnt_side", 5, 1);
        addTextureMapping("tnt_bottom", 6, 1);
        addTextureMapping("bookshelf", 7, 1);
        addTextureMapping("cobblestone_mossy", 8, 1);
        addTextureMapping("obsidian", 9, 1);
        addTextureMapping("torch_on", 10, 1);
        addTextureMapping("crafting_table_top", 11, 1);
        addTextureMapping("crafting_table_side", 12, 1);
        addTextureMapping("crafting_table_front", 13, 1);
        addTextureMapping("furnace_top", 14, 1);
        addTextureMapping("furnace_side", 15, 1);

        addTextureMapping("furnace_front_off", 0, 2);
        addTextureMapping("furnace_front_on", 1, 2);
        addTextureMapping("chest_front", 2, 2);
        addTextureMapping("diamond_block", 3, 2);
        addTextureMapping("gold_block", 4, 2);
        addTextureMapping("iron_block", 5, 2);
        addTextureMapping("lapis_ore", 6, 2);
        addTextureMapping("lapis_block", 7, 2);
        addTextureMapping("redstone_ore", 8, 2);
        addTextureMapping("sponge", 9, 2);
        addTextureMapping("snow", 10, 2);
        addTextureMapping("ice", 11, 2);
        addTextureMapping("cactus_side", 12, 2);
        addTextureMapping("clay", 13, 2);
        addTextureMapping("netherrack", 14, 2);
        addTextureMapping("soul_sand", 15, 2);

        addTextureMapping("glowstone", 0, 3);
        addTextureMapping("noteblock", 1, 3);
        addTextureMapping("dispenser_front_horizontal", 2, 3);
        addTextureMapping("sandstone_top", 3, 3);
        addTextureMapping("sandstone_bottom", 4, 3);
        addTextureMapping("sandstone_normal", 5, 3);

        // Default/missing texture
        addTextureMapping("missing_tile", 15, 15);
    }

    private void addTextureMapping(String name, int x, int y) {
        int texPerRow = atlasWidth / textureSize;
        float uvSize = 1.0f / texPerRow;

        // Add small padding to prevent texture bleeding
        float padding = 0.0001f;

        float u1 = x * uvSize + padding;
        float v1 = y * uvSize + padding;
        float u2 = u1 + uvSize - padding * 2;
        float v2 = v1 + uvSize - padding * 2;

        textureCoordinates.put(name, new float[]{u1, v1, u2, v2});
    }

    public float[] getUVs(String textureName) {
        float[] uvs = textureCoordinates.get(textureName);
        if (uvs == null) {
            uvs = textureCoordinates.get("missing_tile");
        }
        return uvs;
    }

    public void bind(int textureUnit) {
        glActiveTexture(GL_TEXTURE0 + textureUnit);
        glBindTexture(GL_TEXTURE_2D, textureId);
    }

    public void unbind() {
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public void cleanup() {
        glDeleteTextures(textureId);
    }
}