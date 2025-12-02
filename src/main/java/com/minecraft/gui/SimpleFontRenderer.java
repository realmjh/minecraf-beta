package com.minecraft.gui;

import java.util.ArrayList;
import java.util.List;

/**
 * A simple bitmap-style font renderer that draws text using solid colored rectangles
 * This is a fallback when texture-based font rendering has issues
 * Each character is 6x8 pixels
 */
public class SimpleFontRenderer {

    private static final int CHAR_WIDTH = 6;
    private static final int CHAR_HEIGHT = 8;

    public SimpleFontRenderer() {
    }

    /**
     * Build vertex data for rendering text at the specified position
     * Returns an array of floats in the format: [x, y, z, u, v, r, g, b, a] (9 floats per vertex, 4 vertices per pixel)
     */
    public float[] buildTextVertices(String text, float x, float y, float scale, float r, float g, float b, float a) {
        if (text == null || text.isEmpty()) return new float[0];

        List<Float> vertices = new ArrayList<>();
        float currentX = x;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (c == ' ') {
                currentX += CHAR_WIDTH * scale;
                continue;
            } else if (c == '\n') {
                currentX = x;
                y += CHAR_HEIGHT * scale + 2 * scale;
                continue;
            }

            // Get the pixel pattern for this character
            boolean[][] pattern = getCharPattern(c);

            // Render each pixel of the character
            for (int row = 0; row < pattern.length; row++) {
                for (int col = 0; col < pattern[row].length; col++) {
                    if (pattern[row][col]) {
                        float pixelX = currentX + col * scale;
                        float pixelY = y + row * scale;

                        // Add a 1x1 pixel quad
                        addPixelQuad(vertices, pixelX, pixelY, scale, scale, r, g, b, a);
                    }
                }
            }

            currentX += CHAR_WIDTH * scale;
        }

        // Convert List<Float> to float[]
        float[] result = new float[vertices.size()];
        for (int i = 0; i < vertices.size(); i++) {
            result[i] = vertices.get(i);
        }
        return result;
    }

    public float[] buildCenteredTextVertices(String text, float centerX, float y, float scale, float r, float g, float b, float a) {
        float textWidth = getTextWidth(text, scale);
        return buildTextVertices(text, centerX - textWidth / 2, y, scale, r, g, b, a);
    }

    public float getTextWidth(String text, float scale) {
        if (text == null || text.isEmpty()) return 0;
        return text.length() * CHAR_WIDTH * scale;
    }

    public float getTextHeight(float scale) {
        return CHAR_HEIGHT * scale;
    }

    public int getQuadCount(String text) {
        if (text == null || text.isEmpty()) return 0;

        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != ' ' && c != '\n') {
                boolean[][] pattern = getCharPattern(c);
                for (int row = 0; row < pattern.length; row++) {
                    for (int col = 0; col < pattern[row].length; col++) {
                        if (pattern[row][col]) {
                            count++;
                        }
                    }
                }
            }
        }
        return count;
    }

    private void addPixelQuad(List<Float> vertices, float x, float y, float width, float height,
                             float r, float g, float b, float a) {
        // Vertex 0: top-left
        vertices.add(x);
        vertices.add(y);
        vertices.add(0f);
        vertices.add(0f);  // u
        vertices.add(0f);  // v
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);

        // Vertex 1: top-right
        vertices.add(x + width);
        vertices.add(y);
        vertices.add(0f);
        vertices.add(1f);  // u
        vertices.add(0f);  // v
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);

        // Vertex 2: bottom-right
        vertices.add(x + width);
        vertices.add(y + height);
        vertices.add(0f);
        vertices.add(1f);  // u
        vertices.add(1f);  // v
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);

        // Vertex 3: bottom-left
        vertices.add(x);
        vertices.add(y + height);
        vertices.add(0f);
        vertices.add(0f);  // u
        vertices.add(1f);  // v
        vertices.add(r);
        vertices.add(g);
        vertices.add(b);
        vertices.add(a);
    }

    /**
     * Get authentic Minecraft-style 5x7 bitmap pattern for a character
     * Returns a 2D array where true = pixel on, false = pixel off
     * These patterns match the classic Minecraft font style with bold, blocky characters
     */
    private boolean[][] getCharPattern(char c) {
        // Authentic Minecraft-style 5x7 font patterns for common characters
        switch (Character.toUpperCase(c)) {
            case 'A':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, true, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true}
                };
            case 'B':
                return new boolean[][]{
                    {true, true, true, true, false},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, true, true, false},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, true, true, false}
                };
            case 'C':
                return new boolean[][]{
                    {false, true, true, true, true},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {false, true, true, true, true}
                };
            case 'D':
                return new boolean[][]{
                    {true, true, true, true, false},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, true, true, false}
                };
            case 'E':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, true, true, false},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, true, true, true}
                };
            case 'F':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, true, true, false},
                    {true, true, false, false, false},
                    {true, true, false, false, false},
                    {true, true, false, false, false}
                };
            case 'G':
                return new boolean[][]{
                    {false, true, true, true, true},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, false, true, true, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case 'H':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, true, true, true, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true}
                };
            case 'I':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {true, true, true, true, true}
                };
            case 'L':
                return new boolean[][]{
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, true, true, true, true}
                };
            case 'M':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, true, false, true, true},
                    {true, false, true, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true}
                };
            case 'N':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, true, false, false, true},
                    {true, false, true, false, true},
                    {true, false, false, true, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true}
                };
            case 'O':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case 'P':
                return new boolean[][]{
                    {true, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, true, true, true, false},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {true, false, false, false, false}
                };
            case 'R':
                return new boolean[][]{
                    {true, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, true, true, true, false},
                    {true, false, true, false, false},
                    {true, false, false, true, false},
                    {true, false, false, false, true}
                };
            case 'S':
                return new boolean[][]{
                    {false, true, true, true, true},
                    {true, false, false, false, false},
                    {true, false, false, false, false},
                    {false, true, true, true, false},
                    {false, false, false, false, true},
                    {false, false, false, false, true},
                    {true, true, true, true, false}
                };
            case 'T':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false}
                };
            case 'U':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case 'V':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, false, true, false},
                    {false, false, true, false, false}
                };
            case 'Y':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, false, true, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false}
                };
            case '0':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {true, true, false, true, true},
                    {false, true, true, true, false}
                };
            case '1':
                return new boolean[][]{
                    {false, false, true, true, false},
                    {false, true, true, true, false},
                    {false, false, true, true, false},
                    {false, false, true, true, false},
                    {false, false, true, true, false},
                    {false, false, true, true, false},
                    {false, true, true, true, true}
                };
            case '2':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, true, false, true, true},
                    {false, false, false, true, true},
                    {false, false, true, true, false},
                    {false, true, true, false, false},
                    {true, true, false, false, false},
                    {true, true, true, true, true}
                };
            case ':':
                return new boolean[][]{
                    {false, false, false, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, false, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, false, false, false}
                };
            case '3':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {false, false, false, false, true},
                    {false, false, true, true, false},
                    {false, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case '4':
                return new boolean[][]{
                    {false, false, false, true, false},
                    {false, false, true, true, false},
                    {false, true, false, true, false},
                    {true, false, false, true, false},
                    {true, true, true, true, true},
                    {false, false, false, true, false},
                    {false, false, false, true, false}
                };
            case '5':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {true, false, false, false, false},
                    {true, true, true, true, false},
                    {false, false, false, false, true},
                    {false, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case '6':
                return new boolean[][]{
                    {false, false, true, true, false},
                    {false, true, false, false, false},
                    {true, false, false, false, false},
                    {true, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case '7':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {false, false, false, false, true},
                    {false, false, false, true, false},
                    {false, false, true, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false}
                };
            case '8':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, false}
                };
            case '9':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, true, true, true},
                    {false, false, false, false, true},
                    {false, false, false, true, false},
                    {false, true, true, false, false}
                };
            case 'K':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, true, false},
                    {true, false, true, false, false},
                    {true, true, false, false, false},
                    {true, false, true, false, false},
                    {true, false, false, true, false},
                    {true, false, false, false, true}
                };
            case 'W':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, true, false, true},
                    {true, true, false, true, true},
                    {true, false, false, false, true}
                };
            case 'X':
                return new boolean[][]{
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {false, true, false, true, false},
                    {false, false, true, false, false},
                    {false, true, false, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true}
                };
            case 'Z':
                return new boolean[][]{
                    {true, true, true, true, true},
                    {false, false, false, false, true},
                    {false, false, false, true, false},
                    {false, false, true, false, false},
                    {false, true, false, false, false},
                    {true, false, false, false, false},
                    {true, true, true, true, true}
                };
            case 'Q':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, true, false, true},
                    {true, false, false, true, false},
                    {false, true, true, false, true}
                };
            case 'J':
                return new boolean[][]{
                    {false, false, true, true, true},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {true, false, false, true, false},
                    {true, false, false, true, false},
                    {false, true, true, false, false}
                };
            case '.':
                return new boolean[][]{
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, true, true, false, false},
                    {false, true, true, false, false}
                };
            case ',':
                return new boolean[][]{
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, true, false, false, false}
                };
            case '!':
                return new boolean[][]{
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false},
                    {false, false, false, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false}
                };
            case '?':
                return new boolean[][]{
                    {false, true, true, true, false},
                    {true, false, false, false, true},
                    {false, false, false, true, false},
                    {false, false, true, false, false},
                    {false, false, false, false, false},
                    {false, false, true, false, false},
                    {false, false, true, false, false}
                };
            case '-':
                return new boolean[][]{
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {true, true, true, true, true},
                    {false, false, false, false, false},
                    {false, false, false, false, false},
                    {false, false, false, false, false}
                };
            case '/':
                return new boolean[][]{
                    {false, false, false, false, true},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {false, false, true, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false},
                    {true, false, false, false, false}
                };
            case '(':
                return new boolean[][]{
                    {false, false, true, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false},
                    {false, true, false, false, false},
                    {false, false, true, false, false}
                };
            case ')':
                return new boolean[][]{
                    {false, false, true, false, false},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {false, false, false, true, false},
                    {false, false, true, false, false}
                };
            case '%':
                return new boolean[][]{
                    {true, true, false, false, true},
                    {true, true, false, true, false},
                    {false, false, true, false, false},
                    {false, true, false, false, false},
                    {false, false, true, false, false},
                    {false, true, false, true, true},
                    {true, false, false, true, true}
                };
            // Default: draw a simple rectangle for unknown characters
            default:
                return new boolean[][]{
                    {true, true, true, true, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, false, false, false, true},
                    {true, true, true, true, true}
                };
        }
    }

    public void bind() {
        // No texture to bind
    }

    public void cleanup() {
        // No resources to clean up
    }
}
