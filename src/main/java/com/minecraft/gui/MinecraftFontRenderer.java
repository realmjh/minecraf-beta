package com.minecraft.gui;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import org.lwjgl.BufferUtils;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;

/**
 * Renders text using the actual Minecraft font texture in a shader-compatible way
 */
public class MinecraftFontRenderer {

    private int fontTextureId;
    private static final int CHAR_WIDTH = 8;
    private static final int CHAR_HEIGHT = 8;
    private static final int TEXTURE_SIZE = 128; // 16x16 grid of 8x8 characters

    public MinecraftFontRenderer() {
        init();
    }

    private void init() {
        loadFontTexture();
    }

    private void loadFontTexture() {
        try {
            // Try to load the authentic Minecraft font first
            File minecraftFont = new File("src/main/resources/textures/minecraft_font.png");
            BufferedImage image;

            if (minecraftFont.exists()) {
                image = ImageIO.read(minecraftFont);
                System.out.println("Loaded authentic Minecraft font texture");
            } else {
                // Fallback to the original font
                image = ImageIO.read(new File("src/main/resources/textures/font.png"));
                System.out.println("Using fallback font texture");
            }

            int width = image.getWidth();
            int height = image.getHeight();

            int[] pixelsInt = new int[width * height];
            image.getRGB(0, 0, width, height, pixelsInt, 0, width);

            ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);

            for (int i = 0; i < pixelsInt.length; i++) {
                int pixel = pixelsInt[i];
                int r = (pixel >> 16) & 0xFF;
                int g = (pixel >> 8) & 0xFF;
                int b = pixel & 0xFF;
                int a = (pixel >> 24) & 0xFF;

                // For Minecraft font: white pixels are text, transparent/black are background
                // Keep the original colors but ensure proper alpha
                pixels.put((byte) r);
                pixels.put((byte) g);
                pixels.put((byte) b);

                // Use luminance to determine alpha for better quality
                int luminance = (int)(0.299 * r + 0.587 * g + 0.114 * b);
                if (luminance > 10 || a > 10) {
                    pixels.put((byte) 255); // Opaque for text
                } else {
                    pixels.put((byte) 0);   // Transparent for background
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

        } catch (IOException e) {
            System.err.println("Failed to load font texture: " + e.getMessage());
            createFallbackFont();
        }
    }

    private void createFallbackFont() {
        // Create a simple white texture as fallback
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

    /**
     * Build vertex data for text rendering with shaders
     * Returns vertex data in format: x, y, z, u, v, r, g, b, a
     */
    public float[] buildTextVertices(String text, float x, float y, float scale,
                                     float r, float g, float b, float a) {
        if (text == null || text.isEmpty()) return new float[0];

        int charCount = countRenderableChars(text);
        float[] vertices = new float[charCount * 4 * 9]; // 4 vertices per char, 9 floats per vertex

        float currentX = x;
        float currentY = y;
        float charSize = CHAR_WIDTH * scale;
        int vertexIndex = 0;

        for (char c : text.toCharArray()) {
            if (c == '\n') {
                currentX = x;
                currentY += charSize;
                continue;
            }

            if (c >= 32 && c < 128) {
                // Calculate texture coordinates for this character
                int charIndex = c - 32;
                int row = charIndex / 16;
                int col = charIndex % 16;

                float u1 = col / 16.0f;
                float v1 = row / 16.0f;
                float u2 = (col + 1) / 16.0f;
                float v2 = (row + 1) / 16.0f;

                // Top-left vertex
                vertices[vertexIndex++] = currentX;
                vertices[vertexIndex++] = currentY;
                vertices[vertexIndex++] = 0;
                vertices[vertexIndex++] = u1;
                vertices[vertexIndex++] = v1;
                vertices[vertexIndex++] = r;
                vertices[vertexIndex++] = g;
                vertices[vertexIndex++] = b;
                vertices[vertexIndex++] = a;

                // Top-right vertex
                vertices[vertexIndex++] = currentX + charSize;
                vertices[vertexIndex++] = currentY;
                vertices[vertexIndex++] = 0;
                vertices[vertexIndex++] = u2;
                vertices[vertexIndex++] = v1;
                vertices[vertexIndex++] = r;
                vertices[vertexIndex++] = g;
                vertices[vertexIndex++] = b;
                vertices[vertexIndex++] = a;

                // Bottom-right vertex
                vertices[vertexIndex++] = currentX + charSize;
                vertices[vertexIndex++] = currentY + charSize;
                vertices[vertexIndex++] = 0;
                vertices[vertexIndex++] = u2;
                vertices[vertexIndex++] = v2;
                vertices[vertexIndex++] = r;
                vertices[vertexIndex++] = g;
                vertices[vertexIndex++] = b;
                vertices[vertexIndex++] = a;

                // Bottom-left vertex
                vertices[vertexIndex++] = currentX;
                vertices[vertexIndex++] = currentY + charSize;
                vertices[vertexIndex++] = 0;
                vertices[vertexIndex++] = u1;
                vertices[vertexIndex++] = v2;
                vertices[vertexIndex++] = r;
                vertices[vertexIndex++] = g;
                vertices[vertexIndex++] = b;
                vertices[vertexIndex++] = a;

                currentX += charSize * 0.75f; // Slightly tighter character spacing for better look
            } else if (c == ' ') {
                currentX += charSize * 0.5f;
            }
        }

        return vertices;
    }

    /**
     * Build centered text vertices
     */
    public float[] buildCenteredTextVertices(String text, float centerX, float y, float scale,
                                            float r, float g, float b, float a) {
        float width = getStringWidth(text, scale);
        return buildTextVertices(text, centerX - width / 2, y, scale, r, g, b, a);
    }

    /**
     * Get the width of a string when rendered
     */
    public float getStringWidth(String text, float scale) {
        if (text == null || text.isEmpty()) return 0;

        float width = 0;
        float charSize = CHAR_WIDTH * scale;

        for (char c : text.toCharArray()) {
            if (c >= 32 && c < 128) {
                width += charSize * 0.75f; // Match the spacing used in buildTextVertices
            } else if (c == ' ') {
                width += charSize * 0.5f;
            }
        }
        return width;
    }

    /**
     * Get the height of text (single line)
     */
    public float getTextHeight(float scale) {
        return CHAR_HEIGHT * scale;
    }

    /**
     * Count how many characters will actually be rendered (excluding newlines)
     */
    private int countRenderableChars(String text) {
        int count = 0;
        for (char c : text.toCharArray()) {
            if ((c >= 32 && c < 128) && c != '\n') {
                count++;
            }
        }
        return count;
    }

    /**
     * Get the number of quads needed to render the text
     */
    public int getQuadCount(String text) {
        return countRenderableChars(text);
    }

    /**
     * Get the font texture ID for binding
     */
    public int getFontTextureId() {
        return fontTextureId;
    }

    public void cleanup() {
        if (fontTextureId > 0) {
            glDeleteTextures(fontTextureId);
        }
    }
}