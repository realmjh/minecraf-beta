package com.minecraft.gui;

import com.minecraft.block.BlockType;
import com.minecraft.engine.Window;
import com.minecraft.entity.Player;
import com.minecraft.render.TextureAtlas;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class MinecraftHotbarRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;

    private final TextureAtlas blockTextures;
    private final GuiShader guiShader;

    private int widgetsTextureId;

    private static final int HOTBAR_SLOTS = 9;

    // The blocks currently in the hotbar
    private final BlockType[] hotbarItems = {
        BlockType.STONE,
        BlockType.DIRT,
        BlockType.GRASS,
        BlockType.COBBLESTONE,
        BlockType.WOOD_PLANKS,
        BlockType.WOOD_LOG,
        BlockType.GLASS,
        BlockType.TORCH,
        BlockType.TNT
    };

    public MinecraftHotbarRenderer(TextureAtlas blockTextures, GuiShader guiShader) {
        this.blockTextures = blockTextures;
        this.guiShader = guiShader;
        init();
    }

    private void init() {
        // Create VAO, VBO and EBO
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();

        // Load the widgets texture
        loadWidgetsTexture();
    }

    private void loadWidgetsTexture() {
        try {
            BufferedImage image = ImageIO.read(new File("src/main/resources/textures/widgets.png"));
            int width = image.getWidth();
            int height = image.getHeight();

            // Convert image to byte buffer
            int[] pixelsInt = new int[width * height];
            image.getRGB(0, 0, width, height, pixelsInt, 0, width);

            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            for (int i = 0; i < pixelsInt.length; i++) {
                int pixel = pixelsInt[i];
                pixels.put((byte)((pixel >> 16) & 0xFF));     // Red
                pixels.put((byte)((pixel >> 8) & 0xFF));      // Green
                pixels.put((byte)(pixel & 0xFF));             // Blue
                pixels.put((byte)((pixel >> 24) & 0xFF));     // Alpha
            }
            pixels.flip();

            widgetsTextureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, widgetsTextureId);

            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

            glBindTexture(GL_TEXTURE_2D, 0);
        } catch (IOException e) {
            System.err.println("Failed to load widgets.png, using fallback");
            createFallbackTexture();
        }
    }

    private void createFallbackTexture() {
        // Create a simple white texture as fallback
        widgetsTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, widgetsTextureId);
        ByteBuffer pixels = BufferUtils.createByteBuffer(4);
        pixels.put((byte)255).put((byte)255).put((byte)255).put((byte)255);
        pixels.flip();
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    public void render(Window window, Player player) {
        // Enable blending for transparency
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Disable depth test for GUI
        glDisable(GL_DEPTH_TEST);

        // Use GUI shader
        guiShader.bind();

        // Create orthographic projection for 2D rendering
        Matrix4f orthoMatrix = new Matrix4f().ortho(0, window.getWidth(), window.getHeight(), 0, -1, 1);
        guiShader.setUniform("projectionMatrix", orthoMatrix);

        int selectedSlot = player.getSelectedHotbarSlot();

        // First render the hotbar background from widgets.png
        renderHotbarBackground(window, selectedSlot);

        // Then render the items in the slots
        renderHotbarItems(window, selectedSlot);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void renderHotbarBackground(Window window, int selectedSlot) {
        // Bind widgets texture
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, widgetsTextureId);
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1); // Enable texture usage for hotbar

        // Calculate position (centered at bottom)
        float scale = 3.0f; // Scale up the GUI
        float hotbarWidth = 182 * scale;
        float hotbarHeight = 22 * scale;
        float x = (window.getWidth() - hotbarWidth) / 2.0f;
        float y = window.getHeight() - hotbarHeight - 10;

        // Render main hotbar (texture coordinates from widgets.png)
        // Hotbar is at 0,0 with size 182x22 in the texture (256x256)
        drawTexturedRect(x, y, hotbarWidth, hotbarHeight,
                        0.0f, 0.0f, 182.0f/256.0f, 22.0f/256.0f);

        // Render selection highlight
        // Selection is at 0,22 with size 24x24 in the texture
        float slotX = x - scale + (selectedSlot * 20 * scale);
        drawTexturedRect(slotX, y - scale, 24 * scale, 24 * scale,
                        0.0f, 22.0f/256.0f, 24.0f/256.0f, 46.0f/256.0f);
    }

    private void renderHotbarItems(Window window, int selectedSlot) {
        // Bind block textures
        blockTextures.bind(0);
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1); // Enable texture usage for block items

        float scale = 3.0f;
        float hotbarWidth = 182 * scale;
        float startX = (window.getWidth() - hotbarWidth) / 2.0f;
        float startY = window.getHeight() - (22 * scale) - 10;

        // Render each item
        for (int i = 0; i < HOTBAR_SLOTS; i++) {
            if (hotbarItems[i] != null && hotbarItems[i] != BlockType.AIR) {
                float itemX = startX + 3 * scale + i * 20 * scale;
                float itemY = startY + 3 * scale;
                float itemSize = 16 * scale;

                renderBlockItem(itemX, itemY, itemSize, hotbarItems[i]);
            }
        }
    }

    private void renderBlockItem(float x, float y, float size, BlockType blockType) {
        String textureName = getBlockTextureName(blockType);
        float[] uvs = blockTextures.getUVs(textureName);

        if (uvs == null) {
            uvs = blockTextures.getUVs("stone");
        }

        drawTexturedRect(x, y, size, size, uvs[0], uvs[1], uvs[2], uvs[3]);
    }

    private void drawTexturedRect(float x, float y, float width, float height,
                                 float u1, float v1, float u2, float v2) {
        float[] vertices = {
            // Position (x,y,z), TexCoord(u,v), Color(r,g,b,a)
            x, y, 0,                    u1, v1,  1, 1, 1, 1,
            x + width, y, 0,            u2, v1,  1, 1, 1, 1,
            x + width, y + height, 0,   u2, v2,  1, 1, 1, 1,
            x, y + height, 0,           u1, v2,  1, 1, 1, 1
        };

        int[] indices = {0, 1, 2, 0, 2, 3};

        renderQuad(vertices, indices);
    }

    private void renderQuad(float[] vertices, int[] indices) {
        FloatBuffer verticesBuffer = null;
        IntBuffer indicesBuffer = null;

        try {
            glBindVertexArray(vaoId);

            // Upload vertices
            verticesBuffer = MemoryUtil.memAllocFloat(vertices.length);
            verticesBuffer.put(vertices).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferData(GL_ARRAY_BUFFER, verticesBuffer, GL_DYNAMIC_DRAW);

            // Position attribute (location = 0)
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 9 * Float.BYTES, 0);

            // Texture coordinate attribute (location = 1)
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 9 * Float.BYTES, 3 * Float.BYTES);

            // Color attribute (location = 2)
            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 4, GL_FLOAT, false, 9 * Float.BYTES, 5 * Float.BYTES);

            // Upload indices
            indicesBuffer = MemoryUtil.memAllocInt(indices.length);
            indicesBuffer.put(indices).flip();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_DYNAMIC_DRAW);

            // Draw
            glDrawElements(GL_TRIANGLES, indices.length, GL_UNSIGNED_INT, 0);

            glBindVertexArray(0);

        } finally {
            if (verticesBuffer != null) MemoryUtil.memFree(verticesBuffer);
            if (indicesBuffer != null) MemoryUtil.memFree(indicesBuffer);
        }
    }

    private String getBlockTextureName(BlockType type) {
        switch (type) {
            case STONE: return "stone";
            case DIRT: return "dirt";
            case GRASS: return "grass_side";
            case COBBLESTONE: return "cobblestone";
            case WOOD_PLANKS: return "planks_oak";
            case WOOD_LOG: return "log_oak";
            case SAND: return "sand";
            case GRAVEL: return "gravel";
            case GLASS: return "glass";
            case LEAVES: return "leaves_oak";
            case BEDROCK: return "bedrock";
            case WATER: return "water_still";
            case LAVA: return "lava_still";
            case COAL_ORE: return "coal_ore";
            case IRON_ORE: return "iron_ore";
            case GOLD_ORE: return "gold_ore";
            case DIAMOND_ORE: return "diamond_ore";
            case TORCH: return "torch";
            case TNT: return "tnt_side";
            default: return "stone";
        }
    }

    public void cleanup() {
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(1);
        glDisableVertexAttribArray(2);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);

        glBindVertexArray(0);
        glDeleteVertexArrays(vaoId);

        glDeleteTextures(widgetsTextureId);
    }

    public BlockType[] getHotbarItems() {
        return hotbarItems;
    }

    public void setHotbarItem(int slot, BlockType type) {
        if (slot >= 0 && slot < HOTBAR_SLOTS) {
            hotbarItems[slot] = type;
        }
    }
}