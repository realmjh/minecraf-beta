package com.minecraft.gui;

import com.minecraft.engine.Window;
import com.minecraft.GameSettings;
import com.minecraft.render.Renderer;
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

public class OptionsMenu {

    private final GuiShader guiShader;
    private final GameSettings settings;
    private final SimpleFontRenderer fontRenderer;
    private int vaoId;
    private int vboId;
    private int eboId;

    private int guiTextureId;
    private Renderer renderer; // Reference to renderer for applying settings

    // Button states
    private boolean renderDistanceHovered = false;
    private boolean fovHovered = false;
    private boolean vsyncHovered = false;
    private boolean fullscreenHovered = false;
    private boolean doneHovered = false;

    private boolean visible = false;

    // Slider positions (0.0 to 1.0)
    private float renderDistanceSlider = 0.5f;  // 8 chunks default
    private float fovSlider = 0.5f;  // 70 degrees default

    public OptionsMenu(GuiShader guiShader, GameSettings settings) {
        this.guiShader = guiShader;
        this.settings = settings;
        this.fontRenderer = new SimpleFontRenderer();
        init();
    }

    private void init() {
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();

        // Load textures
        loadGuiTexture();

        // Initialize sliders based on current settings
        renderDistanceSlider = (settings.getRenderDistance() - 2) / 14.0f; // 2-16 chunks
        fovSlider = (settings.getFov() - 30) / 80.0f; // 30-110 FOV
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

        // Enable blending for transparency
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Disable depth test for GUI
        glDisable(GL_DEPTH_TEST);

        // Use GUI shader
        guiShader.bind();

        // Create orthographic projection
        Matrix4f orthoMatrix = new Matrix4f().ortho(0, window.getWidth(), window.getHeight(), 0, -1, 1);
        guiShader.setUniform("projectionMatrix", orthoMatrix);

        // Draw dark background
        guiShader.setUniform("useTexture", 0);
        drawBackground(window);

        // Draw title
        drawTitle(window, "Options");

        // Bind GUI texture for controls
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1);

        float scale = 2.0f;
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 100;

        // Draw render distance slider
        drawSlider(centerX - 200*scale, startY, 400*scale, 20*scale,
                  "Render Distance: " + getRenderDistanceText(), renderDistanceSlider, renderDistanceHovered);

        // Draw FOV slider
        drawSlider(centerX - 200*scale, startY + 30*scale, 400*scale, 20*scale,
                  "FOV: " + getFOVText(), fovSlider, fovHovered);

        // Draw VSync toggle button
        drawToggleButton(centerX - 200*scale, startY + 60*scale, 200*scale, 20*scale,
                        "VSync: " + (settings.isVsyncEnabled() ? "ON" : "OFF"), vsyncHovered);

        // Draw Fullscreen toggle button
        drawToggleButton(centerX, startY + 60*scale, 200*scale, 20*scale,
                        "Fullscreen: " + (window.isFullscreen() ? "ON" : "OFF"), fullscreenHovered);

        // Draw Done button
        drawMinecraftButton(centerX - 100*scale, startY + 100*scale, 200*scale, 20*scale,
                          "Done", doneHovered);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void drawBackground(Window window) {
        float[] vertices = {
            0, 0, 0,                              0, 0,  0, 0, 0, 0.7f,
            window.getWidth(), 0, 0,              1, 0,  0, 0, 0, 0.7f,
            window.getWidth(), window.getHeight(), 0,  1, 1,  0, 0, 0, 0.7f,
            0, window.getHeight(), 0,             0, 1,  0, 0, 0, 0.7f
        };

        int[] indices = {0, 1, 2, 0, 2, 3};
        renderQuad(vertices, indices);
    }

    private void drawTitle(Window window, String title) {
        float scale = 2.0f;
        float centerX = window.getWidth() / 2.0f;
        float y = window.getHeight() / 2.0f - 150;

        // Switch to non-textured rendering for font
        guiShader.setUniform("useTexture", 0);

        // Shadow
        renderText(title, centerX + 2, y + 2, scale, 0.25f, 0.25f, 0.25f, 1.0f, true);
        // Main text
        renderText(title, centerX, y, scale, 1.0f, 1.0f, 1.0f, 1.0f, true);

        // Switch back to textured rendering for GUI elements
        guiShader.setUniform("useTexture", 1);
    }

    private void drawSlider(float x, float y, float width, float height, String label, float value, boolean hovered) {
        // Draw label text above slider
        float scale = 1.0f;
        guiShader.setUniform("useTexture", 0);
        renderText(label, x + width/2, y - 15, scale, 0.9f, 0.9f, 0.9f, 1.0f, true);
        guiShader.setUniform("useTexture", 1);

        // Draw slider track using 9-slice button technique
        float texY = 46.0f; // Disabled button texture for track

        // Left cap
        drawTexturedRect(x, y, 4, height,
                        0.0f/256.0f, texY/256.0f, 2.0f/256.0f, (texY + 20.0f)/256.0f);

        // Middle (stretchable)
        drawTexturedRect(x + 4, y, width - 8, height,
                        2.0f/256.0f, texY/256.0f, 198.0f/256.0f, (texY + 20.0f)/256.0f);

        // Right cap
        drawTexturedRect(x + width - 4, y, 4, height,
                        198.0f/256.0f, texY/256.0f, 200.0f/256.0f, (texY + 20.0f)/256.0f);

        // Draw slider knob
        float knobWidth = 20;
        float knobX = x + (width - knobWidth) * value;
        texY = hovered ? 86.0f : 66.0f; // Use button texture for knob

        // Draw knob with 9-slice
        drawTexturedRect(knobX, y - 2, 4, height + 4,
                        0.0f/256.0f, texY/256.0f, 2.0f/256.0f, (texY + 20.0f)/256.0f);
        drawTexturedRect(knobX + 4, y - 2, knobWidth - 8, height + 4,
                        2.0f/256.0f, texY/256.0f, 198.0f/256.0f, (texY + 20.0f)/256.0f);
        drawTexturedRect(knobX + knobWidth - 4, y - 2, 4, height + 4,
                        198.0f/256.0f, texY/256.0f, 200.0f/256.0f, (texY + 20.0f)/256.0f);
    }

    private void drawToggleButton(float x, float y, float width, float height, String text, boolean hovered) {
        drawMinecraftButton(x, y, width, height, text, hovered);
    }

    private void drawMinecraftButton(float x, float y, float width, float height, String text, boolean hovered) {
        float texY = hovered ? 86.0f : 66.0f;

        // Draw button using 9-slice
        drawTexturedRect(x, y, 4, height,
                        0.0f/256.0f, texY/256.0f, 2.0f/256.0f, (texY + 20.0f)/256.0f);

        drawTexturedRect(x + 4, y, width - 8, height,
                        2.0f/256.0f, texY/256.0f, 198.0f/256.0f, (texY + 20.0f)/256.0f);

        drawTexturedRect(x + width - 4, y, 4, height,
                        198.0f/256.0f, texY/256.0f, 200.0f/256.0f, (texY + 20.0f)/256.0f);

        // Draw text on button
        float scale = 1.0f;
        float centerX = x + width / 2;
        float textY = y + height / 2 - fontRenderer.getTextHeight(scale) / 2;

        guiShader.setUniform("useTexture", 0);
        // Shadow
        renderText(text, centerX + 1, textY + 1, scale, 0.25f, 0.25f, 0.25f, 1.0f, true);
        // Main text
        float brightness = hovered ? 1.0f : 0.9f;
        renderText(text, centerX, textY, scale, brightness, brightness, brightness, 1.0f, true);

        guiShader.setUniform("useTexture", 1);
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

    /**
     * Render text using the FontRenderer's vertex building system
     */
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

            verticesBuffer = MemoryUtil.memAllocFloat(vertices.length);
            verticesBuffer.put(vertices).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferData(GL_ARRAY_BUFFER, verticesBuffer, GL_DYNAMIC_DRAW);

            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 9 * Float.BYTES, 0);

            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 9 * Float.BYTES, 3 * Float.BYTES);

            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 4, GL_FLOAT, false, 9 * Float.BYTES, 5 * Float.BYTES);

            indicesBuffer = MemoryUtil.memAllocInt(indices.length);
            indicesBuffer.put(indices).flip();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_DYNAMIC_DRAW);

            glDrawElements(GL_TRIANGLES, indices.length, GL_UNSIGNED_INT, 0);

            glBindVertexArray(0);

        } finally {
            if (verticesBuffer != null) MemoryUtil.memFree(verticesBuffer);
            if (indicesBuffer != null) MemoryUtil.memFree(indicesBuffer);
        }
    }

    public void updateMouseHover(float mouseX, float mouseY, Window window) {
        float scale = 2.0f;
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 100;

        renderDistanceHovered = isPointInRect(mouseX, mouseY,
            centerX - 200*scale, startY, 400*scale, 20*scale);

        fovHovered = isPointInRect(mouseX, mouseY,
            centerX - 200*scale, startY + 30*scale, 400*scale, 20*scale);

        vsyncHovered = isPointInRect(mouseX, mouseY,
            centerX - 200*scale, startY + 60*scale, 200*scale, 20*scale);

        fullscreenHovered = isPointInRect(mouseX, mouseY,
            centerX, startY + 60*scale, 200*scale, 20*scale);

        doneHovered = isPointInRect(mouseX, mouseY,
            centerX - 100*scale, startY + 100*scale, 200*scale, 20*scale);
    }

    private boolean isPointInRect(float px, float py, float x, float y, float width, float height) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public int handleClick(float mouseX, float mouseY, Window window) {
        float scale = 2.0f;
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 100;

        // Check if clicking on slider
        if (renderDistanceHovered) {
            float sliderX = centerX - 200*scale;
            float relativeX = mouseX - sliderX;
            renderDistanceSlider = Math.max(0, Math.min(1, relativeX / (400*scale)));
            int chunks = (int)(2 + renderDistanceSlider * 14);
            settings.setRenderDistance(chunks);
            // Apply render distance to renderer
            if (renderer != null) {
                renderer.setRenderDistance(chunks);
            }
            return 0;
        }

        if (fovHovered) {
            float sliderX = centerX - 200*scale;
            float relativeX = mouseX - sliderX;
            fovSlider = Math.max(0, Math.min(1, relativeX / (400*scale)));
            int fov = (int)(30 + fovSlider * 80);
            settings.setFov(fov);
            // Apply FOV to renderer
            if (renderer != null) {
                renderer.setFov(fov);
            }
            return 0;
        }

        if (vsyncHovered) {
            settings.setVsyncEnabled(!settings.isVsyncEnabled());
            window.setVSync(settings.isVsyncEnabled());
            return 0;
        }

        if (fullscreenHovered) {
            window.toggleFullscreen();
            return 0;
        }

        if (doneHovered) {
            hide();
            return 1; // Return to previous menu
        }

        return 0;
    }

    public void setRenderer(Renderer renderer) {
        this.renderer = renderer;
    }

    private String getRenderDistanceText() {
        int chunks = (int)(2 + renderDistanceSlider * 14);
        return chunks + " chunks";
    }

    private String getFOVText() {
        int fov = (int)(30 + fovSlider * 80);
        return fov + " degrees";
    }

    public void show() {
        visible = true;
    }

    public void hide() {
        visible = false;
        settings.save(); // Save settings when closing options menu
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