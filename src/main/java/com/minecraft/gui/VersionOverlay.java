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

public class VersionOverlay {

    private final GuiShader guiShader;
    private final SimpleFontRenderer fontRenderer;
    private int vaoId;
    private int vboId;
    private int eboId;

    private static final String VERSION = "Minecraft Alpha 1.0.0-beta";

    public VersionOverlay(GuiShader guiShader) {
        this.guiShader = guiShader;
        this.fontRenderer = new SimpleFontRenderer();
        init();
    }

    private void init() {
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();
    }

    public void render(Window window, int fps, int chunksRendered) {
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
        // Don't use textures - use solid colors only
        guiShader.setUniform("useTexture", 0);

        // Draw FPS counter and stats in top-left corner
        drawFPSCounter(10, 10, fps, chunksRendered);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);

        guiShader.unbind();
    }

    private void drawFPSCounter(float x, float y, int fps, int chunksRendered) {
        // Build text for FPS counter
        String fpsText = "FPS: " + fps;
        String chunksText = "Chunks: " + chunksRendered;

        // Set text color to white with slight shadow
        float scale = 2.0f;

        // Draw shadow (black, slightly offset)
        float[] shadowVertices1 = fontRenderer.buildTextVertices(fpsText, x + 1, y + 1, scale, 0.0f, 0.0f, 0.0f, 0.5f);
        float[] shadowVertices2 = fontRenderer.buildTextVertices(chunksText, x + 1, y + 1 + 12 * scale, scale, 0.0f, 0.0f, 0.0f, 0.5f);

        // Draw main text (white)
        float[] textVertices1 = fontRenderer.buildTextVertices(fpsText, x, y, scale, 1.0f, 1.0f, 1.0f, 1.0f);
        float[] textVertices2 = fontRenderer.buildTextVertices(chunksText, x, y + 12 * scale, scale, 1.0f, 1.0f, 1.0f, 1.0f);

        // Build indices for quads
        int quadCount1 = fontRenderer.getQuadCount(fpsText);
        int quadCount2 = fontRenderer.getQuadCount(chunksText);
        int[] indices1 = buildQuadIndices(quadCount1);
        int[] indices2 = buildQuadIndices(quadCount2);

        // Render shadow
        if (shadowVertices1.length > 0) renderQuad(shadowVertices1, indices1);
        if (shadowVertices2.length > 0) renderQuad(shadowVertices2, indices2);

        // Render text
        if (textVertices1.length > 0) renderQuad(textVertices1, indices1);
        if (textVertices2.length > 0) renderQuad(textVertices2, indices2);
    }

    private int[] buildQuadIndices(int quadCount) {
        int[] indices = new int[quadCount * 6];
        for (int i = 0; i < quadCount; i++) {
            int offset = i * 4;
            int indexOffset = i * 6;
            indices[indexOffset] = offset;
            indices[indexOffset + 1] = offset + 1;
            indices[indexOffset + 2] = offset + 2;
            indices[indexOffset + 3] = offset;
            indices[indexOffset + 4] = offset + 2;
            indices[indexOffset + 5] = offset + 3;
        }
        return indices;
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