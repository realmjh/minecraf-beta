package com.minecraft.render;

import com.minecraft.entity.Player;
import com.minecraft.block.BlockType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class HandRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;
    private int vertexCount;

    private float swingProgress = 0.0f;
    private boolean isSwinging = false;
    private float swingSpeed = 10.0f;

    private final TextureAtlas textureAtlas;

    public HandRenderer(TextureAtlas textureAtlas) {
        this.textureAtlas = textureAtlas;
        init();
    }

    private void init() {
        // Create a simple arm/hand mesh (a rectangular prism)
        float armWidth = 0.15f;
        float armHeight = 0.15f;
        float armLength = 0.6f;

        // Position the arm in the bottom right of the screen
        float xOffset = 0.5f;
        float yOffset = -0.3f;
        float zOffset = -0.5f;

        // Get skin texture coordinates (using dirt texture as placeholder for now)
        float[] uvs = textureAtlas.getUVs("dirt");
        float u1 = uvs[0], v1 = uvs[1], u2 = uvs[2], v2 = uvs[3];

        // Create vertices for a box (arm) - 10 floats per vertex: x,y,z, u,v, nx,ny,nz, light, colorTint
        float[] vertices = {
            // Front face
            xOffset - armWidth/2, yOffset - armHeight/2, zOffset,                u1, v2, 0, 0, 1, 1, 0,
            xOffset + armWidth/2, yOffset - armHeight/2, zOffset,                u2, v2, 0, 0, 1, 1, 0,
            xOffset + armWidth/2, yOffset + armHeight/2, zOffset,                u2, v1, 0, 0, 1, 1, 0,
            xOffset - armWidth/2, yOffset + armHeight/2, zOffset,                u1, v1, 0, 0, 1, 1, 0,

            // Back face
            xOffset - armWidth/2, yOffset - armHeight/2, zOffset - armLength,    u1, v2, 0, 0, -1, 1, 0,
            xOffset + armWidth/2, yOffset - armHeight/2, zOffset - armLength,    u2, v2, 0, 0, -1, 1, 0,
            xOffset + armWidth/2, yOffset + armHeight/2, zOffset - armLength,    u2, v1, 0, 0, -1, 1, 0,
            xOffset - armWidth/2, yOffset + armHeight/2, zOffset - armLength,    u1, v1, 0, 0, -1, 1, 0,

            // Top face
            xOffset - armWidth/2, yOffset + armHeight/2, zOffset,                u1, v2, 0, 1, 0, 1, 0,
            xOffset + armWidth/2, yOffset + armHeight/2, zOffset,                u2, v2, 0, 1, 0, 1, 0,
            xOffset + armWidth/2, yOffset + armHeight/2, zOffset - armLength,    u2, v1, 0, 1, 0, 1, 0,
            xOffset - armWidth/2, yOffset + armHeight/2, zOffset - armLength,    u1, v1, 0, 1, 0, 1, 0,

            // Bottom face
            xOffset - armWidth/2, yOffset - armHeight/2, zOffset,                u1, v2, 0, -1, 0, 0.5f, 0,
            xOffset + armWidth/2, yOffset - armHeight/2, zOffset,                u2, v2, 0, -1, 0, 0.5f, 0,
            xOffset + armWidth/2, yOffset - armHeight/2, zOffset - armLength,    u2, v1, 0, -1, 0, 0.5f, 0,
            xOffset - armWidth/2, yOffset - armHeight/2, zOffset - armLength,    u1, v1, 0, -1, 0, 0.5f, 0,

            // Right face
            xOffset + armWidth/2, yOffset - armHeight/2, zOffset,                u1, v2, 1, 0, 0, 0.8f, 0,
            xOffset + armWidth/2, yOffset - armHeight/2, zOffset - armLength,    u2, v2, 1, 0, 0, 0.8f, 0,
            xOffset + armWidth/2, yOffset + armHeight/2, zOffset - armLength,    u2, v1, 1, 0, 0, 0.8f, 0,
            xOffset + armWidth/2, yOffset + armHeight/2, zOffset,                u1, v1, 1, 0, 0, 0.8f, 0,

            // Left face
            xOffset - armWidth/2, yOffset - armHeight/2, zOffset,                u1, v2, -1, 0, 0, 0.6f, 0,
            xOffset - armWidth/2, yOffset - armHeight/2, zOffset - armLength,    u2, v2, -1, 0, 0, 0.6f, 0,
            xOffset - armWidth/2, yOffset + armHeight/2, zOffset - armLength,    u2, v1, -1, 0, 0, 0.6f, 0,
            xOffset - armWidth/2, yOffset + armHeight/2, zOffset,                u1, v1, -1, 0, 0, 0.6f, 0
        };

        // Create indices
        int[] indices = {
            // Front face
            0, 1, 2, 0, 2, 3,
            // Back face
            4, 6, 5, 4, 7, 6,
            // Top face
            8, 9, 10, 8, 10, 11,
            // Bottom face
            12, 14, 13, 12, 15, 14,
            // Right face
            16, 17, 18, 16, 18, 19,
            // Left face
            20, 22, 21, 20, 23, 22
        };

        vertexCount = indices.length;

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

            // Position attribute
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 10 * Float.BYTES, 0);

            // Texture coordinate attribute
            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 10 * Float.BYTES, 3 * Float.BYTES);

            // Normal attribute
            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 3, GL_FLOAT, false, 10 * Float.BYTES, 5 * Float.BYTES);

            // Light attribute
            glEnableVertexAttribArray(3);
            glVertexAttribPointer(3, 1, GL_FLOAT, false, 10 * Float.BYTES, 8 * Float.BYTES);

            // Color tint attribute
            glEnableVertexAttribArray(4);
            glVertexAttribPointer(4, 1, GL_FLOAT, false, 10 * Float.BYTES, 9 * Float.BYTES);

            // Create EBO
            eboId = glGenBuffers();
            indicesBuffer = MemoryUtil.memAllocInt(indices.length);
            indicesBuffer.put(indices).flip();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_STATIC_DRAW);

            glBindBuffer(GL_ARRAY_BUFFER, 0);
            glBindVertexArray(0);

        } finally {
            if (verticesBuffer != null) {
                MemoryUtil.memFree(verticesBuffer);
            }
            if (indicesBuffer != null) {
                MemoryUtil.memFree(indicesBuffer);
            }
        }
    }

    public void startSwing() {
        if (!isSwinging) {
            isSwinging = true;
            swingProgress = 0.0f;
        }
    }

    public void update(float deltaTime) {
        if (isSwinging) {
            swingProgress += deltaTime * swingSpeed;
            if (swingProgress >= 1.0f) {
                swingProgress = 0.0f;
                isSwinging = false;
            }
        }
    }

    public Matrix4f getHandTransform() {
        Matrix4f transform = new Matrix4f();

        if (isSwinging) {
            // Animate the swing
            float swing = (float) Math.sin(swingProgress * Math.PI);
            transform.rotateX((float) Math.toRadians(-30 * swing));
            transform.translate(0, -0.1f * swing, 0.2f * swing);
        }

        return transform;
    }

    public void render(ShaderProgram shader, Player player) {
        // Calculate hand transform based on animation
        Matrix4f handTransform = getHandTransform();

        // Apply player's held item rotation if needed
        if (player.getMiningProgress() > 0) {
            float miningSwing = (float) Math.sin(player.getMiningProgress() * Math.PI * 8);
            handTransform.rotateX((float) Math.toRadians(-5 * miningSwing));
        }

        shader.setUniform("modelMatrix", handTransform);

        // Render the hand mesh
        glBindVertexArray(vaoId);
        glDrawElements(GL_TRIANGLES, vertexCount, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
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
    }
}