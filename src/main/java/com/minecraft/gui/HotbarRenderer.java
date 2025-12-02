package com.minecraft.gui;

import com.minecraft.block.BlockType;
import com.minecraft.engine.Window;
import com.minecraft.entity.Player;
import com.minecraft.render.TextureAtlas;
import org.joml.Matrix4f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class HotbarRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;

    private final TextureAtlas textureAtlas;
    private final GuiShader guiShader;

    private static final int HOTBAR_SLOTS = 9;
    private float SLOT_SIZE = 40.0f;      // Base size, will scale
    private float SLOT_SPACING = 4.0f;    // Base spacing, will scale
    private float SLOT_BORDER = 2.0f;     // Base border, will scale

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

    public HotbarRenderer(TextureAtlas textureAtlas, GuiShader guiShader) {
        this.textureAtlas = textureAtlas;
        this.guiShader = guiShader;
        init();
    }

    private void init() {
        // Create VAO, VBO and EBO
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();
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

        // Bind texture atlas
        textureAtlas.bind(0);
        guiShader.setUniform("texture_sampler", 0);

        // Calculate GUI scale factor based on window size (prevent tiny GUI in fullscreen)
        float guiScale = Math.min(window.getWidth() / 1920.0f, window.getHeight() / 1080.0f);
        guiScale = Math.max(1.0f, guiScale); // Minimum scale of 1.0

        // Scale GUI elements
        float scaledSlotSize = SLOT_SIZE * guiScale;
        float scaledSpacing = SLOT_SPACING * guiScale;
        float scaledBorder = SLOT_BORDER * guiScale;

        // Calculate hotbar position (centered at bottom of screen)
        float totalWidth = HOTBAR_SLOTS * scaledSlotSize + (HOTBAR_SLOTS - 1) * scaledSpacing;
        float startX = (window.getWidth() - totalWidth) / 2.0f;
        float startY = window.getHeight() - scaledSlotSize - (20.0f * guiScale);

        int selectedSlot = player.getSelectedHotbarSlot();

        // Render each hotbar slot
        for (int i = 0; i < HOTBAR_SLOTS; i++) {
            float x = startX + i * (scaledSlotSize + scaledSpacing);
            float y = startY;

            // Draw slot background (darker for unselected, brighter for selected)
            float brightness = (i == selectedSlot) ? 1.0f : 0.6f;

            // Draw slot border
            drawSlotBorder(x, y, scaledSlotSize, scaledSlotSize, i == selectedSlot);

            // Draw slot background
            drawSlotBackground(x + scaledBorder, y + scaledBorder,
                             scaledSlotSize - 2 * scaledBorder, scaledSlotSize - 2 * scaledBorder,
                             brightness);

            // Draw item in slot
            if (hotbarItems[i] != null && hotbarItems[i] != BlockType.AIR) {
                float iconPadding = 4 * guiScale;
                drawBlockIcon(x + scaledBorder + iconPadding, y + scaledBorder + iconPadding,
                            scaledSlotSize - 2 * scaledBorder - 2 * iconPadding,
                            scaledSlotSize - 2 * scaledBorder - 2 * iconPadding,
                            hotbarItems[i]);
            }

            // Draw slot number
            drawSlotNumber(x + 5 * guiScale, y + 5 * guiScale, i + 1);
        }

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void drawSlotBorder(float x, float y, float width, float height, boolean selected) {
        // Draw a border quad
        float borderColor = selected ? 1.0f : 0.3f;
        float alpha = selected ? 1.0f : 0.8f;

        float[] vertices = {
            // Outer border vertices - position (x,y,z), texCoord(u,v), color(r,g,b,a)
            x, y, 0,                    0, 0,  borderColor, borderColor, borderColor, alpha,
            x + width, y, 0,            1, 0,  borderColor, borderColor, borderColor, alpha,
            x + width, y + height, 0,   1, 1,  borderColor, borderColor, borderColor, alpha,
            x, y + height, 0,           0, 1,  borderColor, borderColor, borderColor, alpha
        };

        int[] indices = {0, 1, 2, 0, 2, 3};

        renderQuad(vertices, indices);
    }

    private void drawSlotBackground(float x, float y, float width, float height, float brightness) {
        // Draw background with stone texture
        float[] uvs = textureAtlas.getUVs("stone");
        float u1 = uvs[0], v1 = uvs[1], u2 = uvs[2], v2 = uvs[3];

        float color = brightness * 0.3f; // Dark background

        float[] vertices = {
            x, y, 0,                    u1, v1,  color, color, color, 0.7f,
            x + width, y, 0,            u2, v1,  color, color, color, 0.7f,
            x + width, y + height, 0,   u2, v2,  color, color, color, 0.7f,
            x, y + height, 0,           u1, v2,  color, color, color, 0.7f
        };

        int[] indices = {0, 1, 2, 0, 2, 3};

        renderQuad(vertices, indices);
    }

    private void drawBlockIcon(float x, float y, float width, float height, BlockType blockType) {
        // Get texture for this block type
        String textureName = getBlockTextureName(blockType);
        float[] uvs = textureAtlas.getUVs(textureName);

        if (uvs == null) {
            // Fallback to stone if texture not found
            uvs = textureAtlas.getUVs("stone");
        }

        float u1 = uvs[0], v1 = uvs[1], u2 = uvs[2], v2 = uvs[3];

        float[] vertices = {
            x, y, 0,                    u1, v1,  1, 1, 1, 1,
            x + width, y, 0,            u2, v1,  1, 1, 1, 1,
            x + width, y + height, 0,   u2, v2,  1, 1, 1, 1,
            x, y + height, 0,           u1, v2,  1, 1, 1, 1
        };

        int[] indices = {0, 1, 2, 0, 2, 3};

        renderQuad(vertices, indices);
    }

    private void drawSlotNumber(float x, float y, int number) {
        // For now, we'll skip rendering numbers as it requires text rendering
        // This would typically use a font texture atlas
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
            case GRASS: return "grass_side"; // Use side texture for icon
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