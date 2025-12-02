package com.minecraft.gui;

import com.minecraft.engine.Window;
import org.joml.Matrix4f;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class PauseMenu {

    private final GuiShader guiShader;
    private final MinecraftFontRenderer fontRenderer;
    private Window window;
    private int fontTextureId;
    private int vaoId;
    private int vboId;
    private int eboId;
    private int guiTextureId;

    // Button states
    private boolean resumeHovered = false;
    private boolean optionsHovered = false;
    private boolean mainMenuHovered = false;

    // Button positions
    private final float BUTTON_WIDTH = 300;
    private final float BUTTON_HEIGHT = 40;
    private final float BUTTON_SPACING = 50;

    private boolean visible = false;

    public PauseMenu(GuiShader guiShader) {
        this.guiShader = guiShader;
        this.fontRenderer = new MinecraftFontRenderer();
        init();
    }

    private void init() {
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();
        loadGuiTexture();
    }

    private void loadGuiTexture() {
        try {
            BufferedImage image = ImageIO.read(new File("src/main/resources/textures/gui.png"));
            int width = image.getWidth();
            int height = image.getHeight();

            int[] pixelsInt = new int[width * height];
            image.getRGB(0, 0, width, height, pixelsInt, 0, width);

            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
            for (int i = 0; i < pixelsInt.length; i++) {
                int pixel = pixelsInt[i];
                pixels.put((byte)((pixel >> 16) & 0xFF));
                pixels.put((byte)((pixel >> 8) & 0xFF));
                pixels.put((byte)(pixel & 0xFF));
                pixels.put((byte)((pixel >> 24) & 0xFF));
            }
            pixels.flip();

            guiTextureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, guiTextureId);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glBindTexture(GL_TEXTURE_2D, 0);
        } catch (IOException e) {
            System.err.println("Failed to load gui.png: " + e.getMessage());
        }
    }

    public void render(Window window) {
        if (!visible) return;
        this.window = window;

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

        // Draw dark background overlay (no texture)
        guiShader.setUniform("useTexture", 0);
        drawBackground(window);

        // Draw "Game Paused" title (no texture)
        drawTitle(window);

        // Bind GUI texture for buttons
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1);

        // Calculate button positions
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 40;

        // Draw buttons with Minecraft textures
        drawMinecraftButton(centerX - BUTTON_WIDTH/2, startY, BUTTON_WIDTH, BUTTON_HEIGHT,
                  "Back to Game", resumeHovered);

        drawMinecraftButton(centerX - BUTTON_WIDTH/2, startY + BUTTON_SPACING, BUTTON_WIDTH, BUTTON_HEIGHT,
                  "Options", optionsHovered);

        drawMinecraftButton(centerX - BUTTON_WIDTH/2, startY + BUTTON_SPACING * 2, BUTTON_WIDTH, BUTTON_HEIGHT,
                  "Save and Quit to Title", mainMenuHovered);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void drawBackground(Window window) {
        // Semi-transparent black background
        float[] vertices = {
            0, 0, 0,                              0, 0,  0, 0, 0, 0.6f,
            window.getWidth(), 0, 0,              1, 0,  0, 0, 0, 0.6f,
            window.getWidth(), window.getHeight(), 0,  1, 1,  0, 0, 0, 0.6f,
            0, window.getHeight(), 0,             0, 1,  0, 0, 0, 0.6f
        };

        int[] indices = {0, 1, 2, 0, 2, 3};
        renderQuad(vertices, indices);
    }

    private void drawTitle(Window window) {
        String title = "Game Paused";
        float scale = 2.0f;
        float centerX = window.getWidth() / 2.0f;
        float y = window.getHeight() / 2.0f - 120;

        // Bind font texture for text rendering
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, fontRenderer.getFontTextureId());
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1);

        // Draw title with shadow
        renderText(title, centerX + 2, y + 2, scale, 0.25f, 0.25f, 0.25f, 1.0f, true);
        renderText(title, centerX, y, scale, 1.0f, 1.0f, 1.0f, 1.0f, true);

        // Switch back to GUI texture
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
    }

    private void drawMinecraftButton(float x, float y, float width, float height, String text, boolean hovered) {
        // Use Minecraft button texture (9-slice rendering)
        float texY = hovered ? 86.0f : 66.0f; // Hovered vs normal button texture

        // Draw button using 9-slice technique
        // Left cap (2px wide)
        drawTexturedRect(x, y, 4, height,
                        0.0f/256.0f, texY/256.0f, 2.0f/256.0f, (texY + 20.0f)/256.0f);

        // Middle (stretchable)
        drawTexturedRect(x + 4, y, width - 8, height,
                        2.0f/256.0f, texY/256.0f, 198.0f/256.0f, (texY + 20.0f)/256.0f);

        // Right cap (2px wide)
        drawTexturedRect(x + width - 4, y, 4, height,
                        198.0f/256.0f, texY/256.0f, 200.0f/256.0f, (texY + 20.0f)/256.0f);

        // Draw button text - bind font texture
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, fontRenderer.getFontTextureId());
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1);

        float scale = 1.2f;
        float centerX = x + width / 2;
        float centerY = y + height / 2;
        float textY = centerY - fontRenderer.getTextHeight(scale) / 2;

        // Shadow
        renderText(text, centerX + 1, textY + 1, scale, 0.25f, 0.25f, 0.25f, 1.0f, true);
        // Main text
        float textBrightness = hovered ? 1.0f : 0.9f;
        renderText(text, centerX, textY, scale, textBrightness, textBrightness, textBrightness, 1.0f, true);

        // Switch back to GUI texture
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
    }

    private void drawTexturedRect(float x, float y, float width, float height,
                                 float u1, float v1, float u2, float v2) {
        float[] vertices = {
            x, y, 0,                    u1, v1,  1, 1, 1, 1,
            x + width, y, 0,            u2, v1,  1, 1, 1, 1,
            x + width, y + height, 0,   u2, v2,  1, 1, 1, 1,
            x, y + height, 0,           u1, v2,  1, 1, 1, 1
        };

        int[] indices = {0, 1, 2, 0, 2, 3};
        renderQuad(vertices, indices);
    }



    private void renderText(String text, float x, float y, float scale, float r, float g, float b, float a, boolean centered) {
        float[] vertices;
        if (centered) {
            vertices = fontRenderer.buildCenteredTextVertices(text, x, y, scale, r, g, b, a);
        } else {
            vertices = fontRenderer.buildTextVertices(text, x, y, scale, r, g, b, a);
        }

        if (vertices.length == 0) return;

        // Build indices for all quads
        int quadCount = fontRenderer.getQuadCount(text);
        int[] indices = new int[quadCount * 6];
        for (int i = 0; i < quadCount; i++) {
            int baseVertex = i * 4;
            int baseIndex = i * 6;
            indices[baseIndex] = baseVertex;
            indices[baseIndex + 1] = baseVertex + 1;
            indices[baseIndex + 2] = baseVertex + 2;
            indices[baseIndex + 3] = baseVertex;
            indices[baseIndex + 4] = baseVertex + 2;
            indices[baseIndex + 5] = baseVertex + 3;
        }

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

    public void updateMouseHover(float mouseX, float mouseY, Window window) {
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 40;

        // Check each button
        resumeHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH/2, startY, BUTTON_WIDTH, BUTTON_HEIGHT);

        optionsHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH/2, startY + BUTTON_SPACING, BUTTON_WIDTH, BUTTON_HEIGHT);

        mainMenuHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH/2, startY + BUTTON_SPACING * 2, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private boolean isPointInButton(float px, float py, float x, float y, float width, float height) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public int handleClick(float mouseX, float mouseY, Window window) {
        if (resumeHovered) {
            hide();
            return 1; // Resume game
        }
        if (optionsHovered) {
            return 2; // Options menu
        }
        if (mainMenuHovered) {
            return 3; // Return to main menu
        }
        return 0;
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
    }

    public boolean isVisible() {
        return visible;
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

        glDeleteTextures(guiTextureId);
        fontRenderer.cleanup();
    }
}