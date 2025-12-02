package com.minecraft.render;

import com.minecraft.block.Block;
import com.minecraft.entity.Player;
import com.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3i;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class BlockBreakRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;
    private int vertexCount;

    private final TextureAtlas textureAtlas;
    private ShaderProgram breakShader;

    // Current breaking state
    private Vector3i breakingBlock = null;
    private float breakProgress = 0.0f;

    public BlockBreakRenderer(TextureAtlas textureAtlas) {
        this.textureAtlas = textureAtlas;
        init();
    }

    private void init() {
        try {
            // Create shader for block breaking overlay
            breakShader = new ShaderProgram();

            // Vertex shader
            String vertexShader = """
                #version 330

                layout (location=0) in vec3 position;
                layout (location=1) in vec2 texCoord;
                layout (location=2) in vec3 normal;
                layout (location=3) in float light;
                layout (location=4) in float colorTint;

                out vec2 outTexCoord;

                uniform mat4 projectionMatrix;
                uniform mat4 viewMatrix;
                uniform mat4 modelMatrix;

                void main() {
                    gl_Position = projectionMatrix * viewMatrix * modelMatrix * vec4(position, 1.0);
                    outTexCoord = texCoord;
                }
                """;

            // Fragment shader with transparency for crack overlay
            String fragmentShader = """
                #version 330

                in vec2 outTexCoord;

                out vec4 fragColor;

                uniform float breakProgress;

                void main() {
                    // Calculate which crack stage to show (0-9)
                    int stage = int(breakProgress * 10.0);

                    // For now, just darken the block based on progress
                    // In a real implementation, we'd have crack textures
                    float darkness = 1.0 - (breakProgress * 0.7);

                    // Create a crack pattern using texture coordinates
                    float crackPattern = 0.0;
                    if (breakProgress > 0.0) {
                        // Simple procedural crack pattern
                        float x = outTexCoord.x * 10.0;
                        float y = outTexCoord.y * 10.0;

                        // Create crack lines
                        if (breakProgress > 0.2 && (abs(x - 5.0) < 0.3 || abs(y - 5.0) < 0.3)) {
                            crackPattern = 1.0;
                        }
                        if (breakProgress > 0.4 && (abs(x - y) < 0.3 || abs(x + y - 10.0) < 0.3)) {
                            crackPattern = 1.0;
                        }
                        if (breakProgress > 0.6) {
                            // More cracks
                            float dist = distance(vec2(x, y), vec2(5.0, 5.0));
                            if (mod(dist, 2.0) < 0.3) {
                                crackPattern = 1.0;
                            }
                        }
                    }

                    // Mix black cracks with transparency
                    if (crackPattern > 0.5) {
                        fragColor = vec4(0.0, 0.0, 0.0, breakProgress);
                    } else {
                        fragColor = vec4(0.0, 0.0, 0.0, 0.0);
                    }
                }
                """;

            breakShader.createVertexShader(vertexShader);
            breakShader.createFragmentShader(fragmentShader);
            breakShader.link();

            breakShader.createUniform("projectionMatrix");
            breakShader.createUniform("viewMatrix");
            breakShader.createUniform("modelMatrix");
            breakShader.createUniform("breakProgress");

        } catch (Exception e) {
            e.printStackTrace();
        }

        // Create mesh for a single block face overlay
        createBreakMesh();
    }

    private void createBreakMesh() {
        // We'll create meshes dynamically when needed
        // This is just initialization
        vaoId = glGenVertexArrays();
        vboId = glGenBuffers();
        eboId = glGenBuffers();
    }

    public void renderBreakingBlock(Player player, World world, Matrix4f projectionMatrix, Matrix4f viewMatrix) {
        Vector3i targetBlock = player.getMiningBlock();
        if (targetBlock == null) {
            breakingBlock = null;
            return;
        }

        float progress = player.getMiningProgress();
        if (progress <= 0) {
            breakingBlock = null;
            return;
        }

        // Check if we're breaking a different block
        if (breakingBlock == null || !breakingBlock.equals(targetBlock)) {
            breakingBlock = new Vector3i(targetBlock);
            breakProgress = 0.0f;
        }

        breakProgress = progress;

        // Get the block at this position
        Block block = world.getBlock(targetBlock.x, targetBlock.y, targetBlock.z);
        if (block == null) {
            return;
        }

        // Enable blending for transparency
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Disable depth writing so overlay appears on top
        glDepthMask(false);

        // Use break shader
        breakShader.bind();

        // Set uniforms
        breakShader.setUniform("projectionMatrix", projectionMatrix);
        breakShader.setUniform("viewMatrix", viewMatrix);
        breakShader.setUniform("breakProgress", breakProgress);

        // Create model matrix for block position
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(targetBlock.x, targetBlock.y, targetBlock.z);

        breakShader.setUniform("modelMatrix", modelMatrix);

        // Bind texture (not really used yet, but needed)
        textureAtlas.bind(0);

        // Render overlay on each visible face
        renderBreakOverlay(targetBlock, world);

        // Restore states
        glDepthMask(true);
        glDisable(GL_BLEND);

        breakShader.unbind();
    }

    private void renderBreakOverlay(Vector3i pos, World world) {
        // For each face of the block, render the crack overlay if that face is visible
        float offset = -0.001f; // Small negative offset to render just on the block surface

        // Check each face and render crack overlay
        for (int face = 0; face < 6; face++) {
            if (isFaceVisible(pos, face, world)) {
                renderFaceOverlay(face, offset);
            }
        }
    }

    private boolean isFaceVisible(Vector3i pos, int face, World world) {
        // Check if adjacent block is transparent/air
        int dx = 0, dy = 0, dz = 0;

        switch(face) {
            case 0: dy = 1; break;  // Top
            case 1: dy = -1; break; // Bottom
            case 2: dz = 1; break;  // Front
            case 3: dz = -1; break; // Back
            case 4: dx = 1; break;  // Right
            case 5: dx = -1; break; // Left
        }

        Block adjacent = world.getBlock(pos.x + dx, pos.y + dy, pos.z + dz);
        return adjacent == null || !adjacent.isOpaque();
    }

    private void renderFaceOverlay(int face, float offset) {
        // Create vertices for this face with slight offset
        float[] vertices = new float[40]; // 4 vertices * 10 floats
        int[] indices = {0, 1, 2, 0, 2, 3};

        // Define face vertices based on face index
        switch(face) {
            case 0: // Top face
                vertices = new float[] {
                    // x, y, z, u, v, nx, ny, nz, light, tint
                    -0.5f, 0.5f - offset, -0.5f, 0, 0, 0, 1, 0, 1, 0,
                     0.5f, 0.5f - offset, -0.5f, 1, 0, 0, 1, 0, 1, 0,
                     0.5f, 0.5f - offset,  0.5f, 1, 1, 0, 1, 0, 1, 0,
                    -0.5f, 0.5f - offset,  0.5f, 0, 1, 0, 1, 0, 1, 0
                };
                break;
            case 1: // Bottom face
                vertices = new float[] {
                    -0.5f, -0.5f + offset, -0.5f, 0, 0, 0, -1, 0, 1, 0,
                     0.5f, -0.5f + offset, -0.5f, 1, 0, 0, -1, 0, 1, 0,
                     0.5f, -0.5f + offset,  0.5f, 1, 1, 0, -1, 0, 1, 0,
                    -0.5f, -0.5f + offset,  0.5f, 0, 1, 0, -1, 0, 1, 0
                };
                break;
            case 2: // Front face
                vertices = new float[] {
                    -0.5f, -0.5f, 0.5f - offset, 0, 1, 0, 0, 1, 1, 0,
                     0.5f, -0.5f, 0.5f - offset, 1, 1, 0, 0, 1, 1, 0,
                     0.5f,  0.5f, 0.5f - offset, 1, 0, 0, 0, 1, 1, 0,
                    -0.5f,  0.5f, 0.5f - offset, 0, 0, 0, 0, 1, 1, 0
                };
                break;
            case 3: // Back face
                vertices = new float[] {
                    -0.5f, -0.5f, -0.5f + offset, 0, 1, 0, 0, -1, 1, 0,
                     0.5f, -0.5f, -0.5f + offset, 1, 1, 0, 0, -1, 1, 0,
                     0.5f,  0.5f, -0.5f + offset, 1, 0, 0, 0, -1, 1, 0,
                    -0.5f,  0.5f, -0.5f + offset, 0, 0, 0, 0, -1, 1, 0
                };
                break;
            case 4: // Right face
                vertices = new float[] {
                    0.5f - offset, -0.5f, -0.5f, 0, 1, 1, 0, 0, 1, 0,
                    0.5f - offset, -0.5f,  0.5f, 1, 1, 1, 0, 0, 1, 0,
                    0.5f - offset,  0.5f,  0.5f, 1, 0, 1, 0, 0, 1, 0,
                    0.5f - offset,  0.5f, -0.5f, 0, 0, 1, 0, 0, 1, 0
                };
                break;
            case 5: // Left face
                vertices = new float[] {
                    -0.5f + offset, -0.5f, -0.5f, 0, 1, -1, 0, 0, 1, 0,
                    -0.5f + offset, -0.5f,  0.5f, 1, 1, -1, 0, 0, 1, 0,
                    -0.5f + offset,  0.5f,  0.5f, 1, 0, -1, 0, 0, 1, 0,
                    -0.5f + offset,  0.5f, -0.5f, 0, 0, -1, 0, 0, 1, 0
                };
                break;
        }

        // Upload vertices and render
        FloatBuffer verticesBuffer = null;
        IntBuffer indicesBuffer = null;

        try {
            glBindVertexArray(vaoId);

            // Upload vertices
            verticesBuffer = MemoryUtil.memAllocFloat(vertices.length);
            verticesBuffer.put(vertices).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferData(GL_ARRAY_BUFFER, verticesBuffer, GL_DYNAMIC_DRAW);

            // Set vertex attributes
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 10 * Float.BYTES, 0);

            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 10 * Float.BYTES, 3 * Float.BYTES);

            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 3, GL_FLOAT, false, 10 * Float.BYTES, 5 * Float.BYTES);

            glEnableVertexAttribArray(3);
            glVertexAttribPointer(3, 1, GL_FLOAT, false, 10 * Float.BYTES, 8 * Float.BYTES);

            glEnableVertexAttribArray(4);
            glVertexAttribPointer(4, 1, GL_FLOAT, false, 10 * Float.BYTES, 9 * Float.BYTES);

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
        glDisableVertexAttribArray(3);
        glDisableVertexAttribArray(4);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(vboId);
        glDeleteBuffers(eboId);

        glBindVertexArray(0);
        glDeleteVertexArrays(vaoId);

        if (breakShader != null) {
            breakShader.cleanup();
        }
    }
}