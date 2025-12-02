package com.minecraft.gui;

import com.minecraft.engine.Window;
import com.minecraft.render.ShaderProgram;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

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

public class MainMenu {

    private final GuiShader guiShader;
    private final SimpleFontRenderer fontRenderer;
    private int vaoId;
    private int vboId;
    private int eboId;

    private int guiTextureId;

    // Button states
    private boolean singleplayerHovered = false;
    private boolean multiplayerHovered = false;
    private boolean optionsHovered = false;
    private boolean quitHovered = false;

    // Button positions (will be calculated based on window size)
    private final float BUTTON_WIDTH = 200;
    private final float BUTTON_HEIGHT = 20;
    private final float BUTTON_SPACING = 24;

    private boolean visible = false;  // Start hidden

    public MainMenu(GuiShader guiShader) {
        this.guiShader = guiShader;
        this.fontRenderer = new SimpleFontRenderer();
        init();
    }

    private void init() {
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();

        // Load GUI texture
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
                pixels.put((byte)((pixel >> 16) & 0xFF));     // Red
                pixels.put((byte)((pixel >> 8) & 0xFF));      // Green
                pixels.put((byte)(pixel & 0xFF));             // Blue
                pixels.put((byte)((pixel >> 24) & 0xFF));     // Alpha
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
            createFallbackTexture();
        }
    }


    private void createFallbackTexture() {
        guiTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        ByteBuffer pixels = BufferUtils.createByteBuffer(4);
        pixels.put((byte)128).put((byte)128).put((byte)128).put((byte)255);
        pixels.flip();
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        glBindTexture(GL_TEXTURE_2D, 0);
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

        // Create orthographic projection for 2D rendering
        Matrix4f orthoMatrix = new Matrix4f().ortho(0, window.getWidth(), window.getHeight(), 0, -1, 1);
        guiShader.setUniform("projectionMatrix", orthoMatrix);

        // Draw dark background overlay
        guiShader.setUniform("useTexture", 0);
        drawBackground(window);

        // Draw title
        drawTitle(window);

        float scale = 2.0f;  // Scale up buttons for visibility

        // Calculate button positions
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 50;

        // Draw buttons with texture
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        guiShader.setUniform("texture_sampler", 0);
        guiShader.setUniform("useTexture", 1);

        drawMinecraftButton(centerX - BUTTON_WIDTH*scale/2, startY, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale,
                  "Singleplayer", singleplayerHovered);

        drawMinecraftButton(centerX - BUTTON_WIDTH*scale/2, startY + BUTTON_SPACING*scale, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale,
                  "Multiplayer", multiplayerHovered);

        drawMinecraftButton(centerX - BUTTON_WIDTH*scale/2, startY + BUTTON_SPACING*scale * 2, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale,
                  "Options", optionsHovered);

        drawMinecraftButton(centerX - BUTTON_WIDTH*scale/2, startY + BUTTON_SPACING*scale * 3, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale,
                  "Quit Game", quitHovered);

        // Draw version text in bottom left
        drawVersionText(window);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void drawBackground(Window window) {
        // Semi-transparent black background
        float[] vertices = {
            0, 0, 0,                              0, 0,  0, 0, 0, 0.7f,
            window.getWidth(), 0, 0,              1, 0,  0, 0, 0, 0.7f,
            window.getWidth(), window.getHeight(), 0,  1, 1,  0, 0, 0, 0.7f,
            0, window.getHeight(), 0,             0, 1,  0, 0, 0, 0.7f
        };

        int[] indices = {0, 1, 2, 0, 2, 3};
        renderQuad(vertices, indices);
    }

    private void drawTitle(Window window) {
        String title = "MINECRAFT";
        float scale = 3.0f;
        float centerX = window.getWidth() / 2.0f;
        float y = 50;

        // Switch to non-textured rendering for text
        guiShader.setUniform("useTexture", 0);

        // Draw title with shadow effect
        renderText(title, centerX + 2, y + 2, scale, 0.25f, 0.25f, 0.25f, 1.0f, true);
        renderText(title, centerX, y, scale, 1.0f, 1.0f, 1.0f, 1.0f, true);

        // Switch back to textured rendering
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        guiShader.setUniform("useTexture", 1);
    }

    private void drawMinecraftButton(float x, float y, float width, float height, String text, boolean hovered) {
        // Minecraft button texture coordinates in gui.png (256x256)
        // Normal button: 0, 66, 200x20
        // Hovered button: 0, 86, 200x20
        // Disabled button: 0, 46, 200x20

        float texY = hovered ? 86.0f : 66.0f;

        // Draw button using 9-slice technique for proper scaling
        // Left cap (first 2 pixels)
        drawTexturedRect(x, y, 4, height,
                        0.0f/256.0f, texY/256.0f, 2.0f/256.0f, (texY + 20.0f)/256.0f);

        // Middle (stretchable part)
        drawTexturedRect(x + 4, y, width - 8, height,
                        2.0f/256.0f, texY/256.0f, 198.0f/256.0f, (texY + 20.0f)/256.0f);

        // Right cap (last 2 pixels)
        drawTexturedRect(x + width - 4, y, 4, height,
                        198.0f/256.0f, texY/256.0f, 200.0f/256.0f, (texY + 20.0f)/256.0f);

        // Draw text on button
        drawButtonText(x + width/2, y + height/2, text, hovered);
    }

    private void drawButtonText(float centerX, float centerY, String text, boolean hovered) {
        float scale = 1.0f;
        float textY = centerY - fontRenderer.getTextHeight(scale) / 2;

        // Draw text with shadow
        float brightness = hovered ? 1.0f : 0.8f;

        // Switch to non-textured rendering
        guiShader.setUniform("useTexture", 0);

        // Shadow
        renderText(text, centerX + 1, textY + 1, scale, 0.25f, 0.25f, 0.25f, 1.0f, true);
        // Main text
        renderText(text, centerX, textY, scale, brightness, brightness, brightness, 1.0f, true);

        // Switch back to GUI texture
        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        guiShader.setUniform("useTexture", 1);
    }

    private void drawBorder(float x, float y, float width, float height, float borderWidth, float brightness) {
        // Top border
        drawLine(x, y, x + width, y, borderWidth, brightness);
        // Bottom border
        drawLine(x, y + height, x + width, y + height, borderWidth, brightness);
        // Left border
        drawLine(x, y, x, y + height, borderWidth, brightness);
        // Right border
        drawLine(x + width, y, x + width, y + height, borderWidth, brightness);
    }

    private void drawLine(float x1, float y1, float x2, float y2, float width, float brightness) {
        // Calculate line direction and perpendicular
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);

        if (len == 0) return;

        // Normalize and get perpendicular
        dx /= len;
        dy /= len;
        float px = -dy * width / 2;
        float py = dx * width / 2;

        float[] vertices = {
            x1 - px, y1 - py, 0,    0, 0,  brightness, brightness, brightness, 1,
            x1 + px, y1 + py, 0,    1, 0,  brightness, brightness, brightness, 1,
            x2 + px, y2 + py, 0,    1, 1,  brightness, brightness, brightness, 1,
            x2 - px, y2 - py, 0,    0, 1,  brightness, brightness, brightness, 1
        };

        int[] indices = {0, 1, 2, 0, 2, 3};
        renderQuad(vertices, indices);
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

    private void drawTexturedRectWithColor(float x, float y, float width, float height,
                                          float u1, float v1, float u2, float v2,
                                          float r, float g, float b, float a) {
        float[] vertices = {
            // Position (x,y,z), TexCoord(u,v), Color(r,g,b,a)
            x, y, 0,                    u1, v1,  r, g, b, a,
            x + width, y, 0,            u2, v1,  r, g, b, a,
            x + width, y + height, 0,   u2, v2,  r, g, b, a,
            x, y + height, 0,           u1, v2,  r, g, b, a
        };

        int[] indices = {0, 1, 2, 0, 2, 3};
        renderQuad(vertices, indices);
    }

    private void drawVersionText(Window window) {
        String version = "Minecraft Beta 1.0.0";
        float scale = 0.8f;
        float x = 5;
        float y = window.getHeight() - fontRenderer.getTextHeight(scale) - 5;

        // Switch to non-textured rendering
        guiShader.setUniform("useTexture", 0);

        // Shadow
        renderText(version, x + 1, y + 1, scale, 0.25f, 0.25f, 0.25f, 1.0f, false);
        // Main text
        renderText(version, x, y, scale, 0.7f, 0.7f, 0.7f, 1.0f, false);

        glBindTexture(GL_TEXTURE_2D, guiTextureId);
        guiShader.setUniform("useTexture", 1);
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
        float scale = 2.0f;
        float centerX = window.getWidth() / 2.0f;
        float startY = window.getHeight() / 2.0f - 50;

        // Check each button with scale applied
        singleplayerHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH*scale/2, startY, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale);

        multiplayerHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH*scale/2, startY + BUTTON_SPACING*scale, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale);

        optionsHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH*scale/2, startY + BUTTON_SPACING*scale * 2, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale);

        quitHovered = isPointInButton(mouseX, mouseY,
            centerX - BUTTON_WIDTH*scale/2, startY + BUTTON_SPACING*scale * 3, BUTTON_WIDTH*scale, BUTTON_HEIGHT*scale);
    }

    private boolean isPointInButton(float px, float py, float x, float y, float width, float height) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public int handleClick(float mouseX, float mouseY, Window window) {
        if (singleplayerHovered) {
            visible = false;
            return 1; // Start game
        }
        if (multiplayerHovered) {
            return 2; // Multiplayer (not implemented)
        }
        if (optionsHovered) {
            return 3; // Options menu
        }
        if (quitHovered) {
            return 4; // Quit game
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