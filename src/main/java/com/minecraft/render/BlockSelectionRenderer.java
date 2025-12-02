package com.minecraft.render;

import com.minecraft.entity.Player;
import com.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3i;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class BlockSelectionRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;

    private ShaderProgram selectionShader;

    public BlockSelectionRenderer() {
        init();
    }

    private void init() {
        try {
            // Create shader for block selection outline
            selectionShader = new ShaderProgram();

            // Vertex shader
            String vertexShader = """
                #version 330

                layout (location=0) in vec3 position;

                uniform mat4 projectionMatrix;
                uniform mat4 viewMatrix;
                uniform mat4 modelMatrix;

                void main() {
                    gl_Position = projectionMatrix * viewMatrix * modelMatrix * vec4(position, 1.0);
                }
                """;

            // Fragment shader - simple gray color
            String fragmentShader = """
                #version 330

                out vec4 fragColor;

                void main() {
                    fragColor = vec4(0.0, 0.0, 0.0, 0.5); // Semi-transparent black
                }
                """;

            selectionShader.createVertexShader(vertexShader);
            selectionShader.createFragmentShader(fragmentShader);
            selectionShader.link();

            selectionShader.createUniform("projectionMatrix");
            selectionShader.createUniform("viewMatrix");
            selectionShader.createUniform("modelMatrix");

        } catch (Exception e) {
            e.printStackTrace();
        }

        // Create mesh for block outline
        createSelectionBox();
    }

    private void createSelectionBox() {
        // Create vertices for the edges of a cube
        // We'll use lines to draw the outline
        float expand = 0.002f; // Smaller expansion to prevent z-fighting

        float[] vertices = {
            // Bottom square corners
            0.0f - expand, 0.0f - expand, 0.0f - expand,  // 0
            1.0f + expand, 0.0f - expand, 0.0f - expand,  // 1
            1.0f + expand, 0.0f - expand, 1.0f + expand,  // 2
            0.0f - expand, 0.0f - expand, 1.0f + expand,  // 3

            // Top square corners
            0.0f - expand, 1.0f + expand, 0.0f - expand,  // 4
            1.0f + expand, 1.0f + expand, 0.0f - expand,  // 5
            1.0f + expand, 1.0f + expand, 1.0f + expand,  // 6
            0.0f - expand, 1.0f + expand, 1.0f + expand   // 7
        };

        // Indices to draw all 12 edges
        int[] indices = {
            // Bottom square
            0, 1, 1, 2, 2, 3, 3, 0,
            // Top square
            4, 5, 5, 6, 6, 7, 7, 4,
            // Vertical edges
            0, 4, 1, 5, 2, 6, 3, 7
        };

        FloatBuffer verticesBuffer = null;
        IntBuffer indicesBuffer = null;

        try {
            // Create VAO
            vaoId = glGenVertexArrays();
            glBindVertexArray(vaoId);

            // Create VBO
            vboId = glGenBuffers();
            verticesBuffer = MemoryUtil.memAllocFloat(vertices.length);
            verticesBuffer.put(vertices).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferData(GL_ARRAY_BUFFER, verticesBuffer, GL_STATIC_DRAW);

            // Set vertex attributes
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 3 * Float.BYTES, 0);

            // Create EBO
            eboId = glGenBuffers();
            indicesBuffer = MemoryUtil.memAllocInt(indices.length);
            indicesBuffer.put(indices).flip();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_STATIC_DRAW);

            glBindBuffer(GL_ARRAY_BUFFER, 0);
            glBindVertexArray(0);

        } finally {
            if (verticesBuffer != null) MemoryUtil.memFree(verticesBuffer);
            if (indicesBuffer != null) MemoryUtil.memFree(indicesBuffer);
        }
    }

    public void render(Player player, World world, Matrix4f projectionMatrix, Matrix4f viewMatrix) {
        // Get the block the player is looking at
        Vector3i targetBlock = player.getLookingAt(world);
        if (targetBlock == null) {
            return;
        }

        // Enable blending for transparency
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Enable line mode with thicker lines for better visibility
        glLineWidth(3.0f);

        // Disable depth write but keep depth test
        glDepthMask(false);

        // Use selection shader
        selectionShader.bind();

        // Set uniforms
        selectionShader.setUniform("projectionMatrix", projectionMatrix);
        selectionShader.setUniform("viewMatrix", viewMatrix);

        // Create model matrix for block position
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(targetBlock.x, targetBlock.y, targetBlock.z);

        selectionShader.setUniform("modelMatrix", modelMatrix);

        // Render selection box
        glBindVertexArray(vaoId);
        glDrawElements(GL_LINES, 24, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);

        // Restore states
        glDepthMask(true);
        glDisable(GL_BLEND);

        selectionShader.unbind();
    }

    public void cleanup() {
        glDisableVertexAttribArray(0);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);

        glBindVertexArray(0);
        glDeleteVertexArrays(vaoId);

        if (selectionShader != null) {
            selectionShader.cleanup();
        }
    }
}