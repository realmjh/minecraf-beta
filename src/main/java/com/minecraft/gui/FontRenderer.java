package com.minecraft.gui;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.lwjgl.BufferUtils;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;

/**
 * Handles rendering of Minecraft-style bitmap font
 * Font texture is a 128x128 atlas with 16x8 grid of 8x8 characters
 * ASCII characters 32-127 are mapped to the grid
 *
 * This FontRenderer does NOT manage its own VAO/VBO. Instead, it provides
 * vertex data that can be rendered using the caller's rendering system.
 */
public class FontRenderer {

    private int fontTextureId;

    // Font dimensions
    private static final int FONT_ATLAS_WIDTH = 128;
    private static final int FONT_ATLAS_HEIGHT = 128;
    private static final int CHAR_WIDTH = 8;
    private static final int CHAR_HEIGHT = 8;
    private static final int CHARS_PER_ROW = 16;
    private static final int CHARS_PER_COL = 8;

    // Character widths for proportional spacing (optional)
    private int[] charWidths = new int[96]; // ASCII 32-127

    public FontRenderer() {
        init();
    }

    private void init() {
        loadFontTexture();
        initCharWidths();
    }

    private void loadFontTexture() {
        try {
            BufferedImage image = ImageIO.read(new File("src/main/resources/textures/font.png"));
            int width = image.getWidth();
            int height = image.getHeight();

            System.out.println("Loading font texture: " + width + "x" + height);

            int[] pixelsInt = new int[width * height];
            image.getRGB(0, 0, width, height, pixelsInt, 0, width);

            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);

            // Process each pixel - convert to white text on transparent background
            // This handles both light and dark fonts
            for (int i = 0; i < pixelsInt.length; i++) {
                int pixel = pixelsInt[i];
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8) & 0xFF;
                int b = pixel & 0xFF;
                int a = (pixel >> 24) & 0xFF;

                // Calculate luminance (brightness) of the pixel
                int luminance = (int)(0.299 * r + 0.587 * g + 0.114 * b);

                // Use luminance as alpha (bright pixels = opaque, dark pixels = transparent)
                // For dark fonts: bright background (255) becomes transparent, dark text (0) becomes opaque
                // For light fonts: bright text (255) becomes opaque, dark background (0) becomes transparent

                // Check if this looks like a dark font (most pixels are bright)
                boolean isDarkFont = luminance > 128;

                int outputAlpha;
                if (isDarkFont) {
                    // Dark font on light background - invert the luminance
                    outputAlpha = 255 - luminance;
                } else {
                    // Light font on dark background - use luminance directly
                    outputAlpha = luminance;
                }

                // Apply original alpha as well
                outputAlpha = (outputAlpha * a) / 255;

                if (outputAlpha > 10) {
                    // Opaque text pixel - make it white
                    pixels.put((byte) 255); // R
                    pixels.put((byte) 255); // G
                    pixels.put((byte) 255); // B
                    pixels.put((byte) outputAlpha);   // A
                } else {
                    // Transparent pixel
                    pixels.put((byte) 0);
                    pixels.put((byte) 0);
                    pixels.put((byte) 0);
                    pixels.put((byte) 0);
                }
            }
            pixels.flip();

            fontTextureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, fontTextureId);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glBindTexture(GL_TEXTURE_2D, 0);

            System.out.println("Font texture loaded successfully (ID: " + fontTextureId + ")");

        } catch (IOException e) {
            System.err.println("Failed to load font.png: " + e.getMessage());
            e.printStackTrace();
            createFallbackFont();
        }
    }

    private void createFallbackFont() {
        // Create a simple fallback texture
        fontTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, fontTextureId);

        ByteBuffer pixels = BufferUtils.createByteBuffer(4);
        pixels.put((byte) 255).put((byte) 255).put((byte) 255).put((byte) 255);
        pixels.flip();

        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private void initCharWidths() {
        // Default: all characters are 8 pixels wide
        // Can be customized for proportional font
        for (int i = 0; i < charWidths.length; i++) {
            charWidths[i] = 8;
        }

        // Space is narrower
        charWidths[0] = 4; // space (ASCII 32)

        // Punctuation is narrower
        charWidths['.'-32] = 2;
        charWidths[','-32] = 2;
        charWidths[':'-32] = 2;
        charWidths[';'-32] = 2;
        charWidths['!'-32] = 2;
        charWidths['\''-32] = 2;
        charWidths['|'-32] = 2;

        // Lowercase 'i' and 'l' are narrower
        charWidths['i'-32] = 4;
        charWidths['l'-32] = 4;
    }

    /**
     * Build vertex data for rendering text at the specified position
     * Returns an array of floats in the format: [x, y, z, u, v, r, g, b, a] (9 floats per vertex, 4 vertices per character)
     *
     * @param text The text to draw
     * @param x X position (pixels)
     * @param y Y position (pixels)
     * @param scale Scale factor (1.0 = normal size)
     * @param r Red component (0-1)
     * @param g Green component (0-1)
     * @param b Blue component (0-1)
     * @param a Alpha component (0-1)
     * @return Array of vertex data
     */
    public float[] buildTextVertices(String text, float x, float y, float scale, float r, float g, float b, float a) {
        if (text == null || text.isEmpty()) return new float[0];

        List<Float> vertices = new ArrayList<>();

        float charWidth = CHAR_WIDTH * scale;
        float charHeight = CHAR_HEIGHT * scale;
        float currentX = x;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            // Only render printable ASCII characters
            if (c >= 32 && c < 128) {
                int charIndex = c - 32;
                int row = charIndex / CHARS_PER_ROW;
                int col = charIndex % CHARS_PER_ROW;

                // Calculate texture coordinates
                float u1 = (col * CHAR_WIDTH) / (float) FONT_ATLAS_WIDTH;
                float v1 = (row * CHAR_HEIGHT) / (float) FONT_ATLAS_HEIGHT;
                float u2 = ((col + 1) * CHAR_WIDTH) / (float) FONT_ATLAS_WIDTH;
                float v2 = ((row + 1) * CHAR_HEIGHT) / (float) FONT_ATLAS_HEIGHT;

                // Build character quad vertices
                addCharQuadVertices(vertices, currentX, y, charWidth, charHeight, u1, v1, u2, v2, r, g, b, a);

                // Advance cursor
                currentX += charWidth;
            } else if (c == ' ') {
                // Space character
                currentX += 4 * scale;
            } else if (c == '\n') {
                // New line
                currentX = x;
                y += charHeight + 2 * scale;
            }
        }

        // Convert List<Float> to float[]
        float[] result = new float[vertices.size()];
        for (int i = 0; i < vertices.size(); i++) {
            result[i] = vertices.get(i);
        }
        return result;
    }

    /**
     * Build vertices with default white color
     */
    public float[] buildTextVertices(String text, float x, float y, float scale) {
        return buildTextVertices(text, x, y, scale, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    /**
     * Build vertices for centered text
     */
    public float[] buildCenteredTextVertices(String text, float centerX, float y, float scale, float r, float g, float b, float a) {
        float textWidth = getTextWidth(text, scale);
        return buildTextVertices(text, centerX - textWidth / 2, y, scale, r, g, b, a);
    }

    /**
     * Build vertices for centered text with default white color
     */
    public float[] buildCenteredTextVertices(String text, float centerX, float y, float scale) {
        return buildCenteredTextVertices(text, centerX, y, scale, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    /**
     * Get the width of the text in pixels
     */
    public float getTextWidth(String text, float scale) {
        if (text == null || text.isEmpty()) return 0;

        float width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 32 && c < 128) {
                width += CHAR_WIDTH * scale;
            } else if (c == ' ') {
                width += 4 * scale;
            }
        }
        return width;
    }

    /**
     * Get the height of text
     */
    public float getTextHeight(float scale) {
        return CHAR_HEIGHT * scale;
    }

    /**
     * Helper to add vertices for a single character quad to the list
     */
    private void addCharQuadVertices(List<Float> vertices, float x, float y, float width, float height,
                                     float u1, float v1, float u2, float v2,
                                     float r, float g, float b, float a) {
        // Vertex 0: top-left
        vertices.add(x);
        vertices.add(y);
        vertices.add(0f);
        vertices.add(u1);
        vertices.add(v1);
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);

        // Vertex 1: top-right
        vertices.add(x + width);
        vertices.add(y);
        vertices.add(0f);
        vertices.add(u2);
        vertices.add(v1);
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);

        // Vertex 2: bottom-right
        vertices.add(x + width);
        vertices.add(y + height);
        vertices.add(0f);
        vertices.add(u2);
        vertices.add(v2);
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);

        // Vertex 3: bottom-left
        vertices.add(x);
        vertices.add(y + height);
        vertices.add(0f);
        vertices.add(u1);
        vertices.add(v2);
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);
    }

    /**
     * Get the number of quads needed to render the text
     */
    public int getQuadCount(String text) {
        if (text == null || text.isEmpty()) return 0;

        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 32 && c < 128) {
                count++;
            }
        }
        return count;
    }

    /**
     * Bind the font texture for rendering
     */
    public void bind() {
        glBindTexture(GL_TEXTURE_2D, fontTextureId);
    }

    /**
     * Unbind the font texture
     */
    public void unbind() {
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    /**
     * Get the OpenGL texture ID for the font
     */
    public int getFontTextureId() {
        return fontTextureId;
    }

    /**
     * Clean up OpenGL resources
     */
    public void cleanup() {
        if (fontTextureId > 0) {
            glDeleteTextures(fontTextureId);
        }
    }
}
