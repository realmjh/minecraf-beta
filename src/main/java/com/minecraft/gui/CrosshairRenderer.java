package com.minecraft.gui;

import com.minecraft.engine.Window;
import org.joml.Matrix4f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class CrosshairRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;

    private final GuiShader guiShader;

    public CrosshairRenderer(GuiShader guiShader) {
        this.guiShader = guiShader;
        init();
    }

    private void init() {
        // Create VAO, VBO and EBO
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();
    }

    public void render(Window window) {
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
        // Don't use textures for crosshair - use solid white color
        guiShader.setUniform("useTexture", 0);

        // Draw crosshair in the center of the screen
        float centerX = window.getWidth() / 2.0f;
        float centerY = window.getHeight() / 2.0f;

        // Draw thick solid white crosshair
        float crosshairSize = 20.0f;  // Larger size
        float thickness = 5.0f;        // Much thicker
        float gapSize = 3.0f;          // Slightly larger gap

        // Vertical line (top part)
        drawLine(centerX - thickness/2, centerY - crosshairSize,
                thickness, crosshairSize - gapSize,
                1.0f, 1.0f, 1.0f, 1.0f);

        // Vertical line (bottom part)
        drawLine(centerX - thickness/2, centerY + gapSize,
                thickness, crosshairSize - gapSize,
                1.0f, 1.0f, 1.0f, 1.0f);

        // Horizontal line (left part)
        drawLine(centerX - crosshairSize, centerY - thickness/2,
                crosshairSize - gapSize, thickness,
                1.0f, 1.0f, 1.0f, 1.0f);

        // Horizontal line (right part)
        drawLine(centerX + gapSize, centerY - thickness/2,
                crosshairSize - gapSize, thickness,
                1.0f, 1.0f, 1.0f, 1.0f);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void drawLine(float x, float y, float width, float height, float r, float g, float b, float a) {
        // Create a simple white quad for the line
        float[] vertices = {
            // position (x,y,z), texCoord(u,v), color(r,g,b,a)
            x, y, 0,                    0, 0,  r, g, b, a,
            x + width, y, 0,            1, 0,  r, g, b, a,
            x + width, y + height, 0,   1, 1,  r, g, b, a,
            x, y + height, 0,           0, 1,  r, g, b, a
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
}