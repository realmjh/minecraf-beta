package com.minecraft.render;

import com.minecraft.entity.Player;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL12.*;
import static org.lwjgl.opengl.GL13.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class PlayerModelRenderer {

    // VAOs for different body parts
    private int headVaoId, bodyVaoId, rightArmVaoId, leftArmVaoId, rightLegVaoId, leftLegVaoId;
    private int headVboId, bodyVboId, rightArmVboId, leftArmVboId, rightLegVboId, leftLegVboId;
    private int headEboId, bodyEboId, rightArmEboId, leftArmEboId, rightLegEboId, leftLegEboId;

    private int textureId;
    private ShaderProgram shader;

    // Animation states
    private float walkAnimation = 0.0f;
    private float armSwingAnimation = 0.0f;

    public PlayerModelRenderer(ShaderProgram shader) {
        this.shader = shader;
        init();
    }

    private void init() {
        loadPlayerTexture();
        createPlayerModel();
    }

    private void loadPlayerTexture() {
        try {
            BufferedImage image = ImageIO.read(new File("src/main/resources/textures/player/steve.png"));
            int width = image.getWidth();
            int height = image.getHeight();

            // Convert to RGBA byte array properly
            int[] pixelsInt = new int[width * height];
            image.getRGB(0, 0, width, height, pixelsInt, 0, width);

            byte[] pixels = new byte[width * height * 4];
            for (int i = 0; i < pixelsInt.length; i++) {
                int pixel = pixelsInt[i];
                pixels[i * 4] = (byte)((pixel >> 16) & 0xFF);     // Red
                pixels[i * 4 + 1] = (byte)((pixel >> 8) & 0xFF);  // Green
                pixels[i * 4 + 2] = (byte)(pixel & 0xFF);         // Blue
                pixels[i * 4 + 3] = (byte)((pixel >> 24) & 0xFF); // Alpha
            }

            textureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, textureId);

            // Upload texture data
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE,
                        org.lwjgl.BufferUtils.createByteBuffer(pixels.length).put(pixels).flip());

            // Set texture parameters
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

            glBindTexture(GL_TEXTURE_2D, 0);
        } catch (IOException e) {
            e.printStackTrace();
            // Create a default texture if loading fails
            createDefaultTexture();
        }
    }

    private void createDefaultTexture() {
        // Create a simple pink/black checkerboard texture for missing texture
        textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);

        int[] pixels = new int[64 * 64];
        for (int i = 0; i < 64; i++) {
            for (int j = 0; j < 64; j++) {
                boolean pink = ((i / 8) + (j / 8)) % 2 == 0;
                pixels[i * 64 + j] = pink ? 0xFFFF00FF : 0xFF000000;
            }
        }

        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 64, 64, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private void createPlayerModel() {
        // Create all body parts
        createHead();
        createBody();
        createRightArm();
        createLeftArm();
        createRightLeg();
        createLeftLeg();
    }

    private void createHead() {
        // Head is 8x8x8 pixels in Minecraft, scale to 0.5 units
        float size = 0.5f;

        // UV coordinates for head in Steve skin (64x64 texture)
        // Head front: 8,8 to 16,16
        // Head back: 24,8 to 32,16
        // Head top: 8,0 to 16,8
        // Head bottom: 16,0 to 24,8
        // Head right: 0,8 to 8,16
        // Head left: 16,8 to 24,16

        float[] vertices = createCubeVertices(size, size, size,
            8.0f/64.0f, 8.0f/64.0f, 16.0f/64.0f, 16.0f/64.0f,   // Front
            24.0f/64.0f, 8.0f/64.0f, 32.0f/64.0f, 16.0f/64.0f,  // Back
            8.0f/64.0f, 0.0f/64.0f, 16.0f/64.0f, 8.0f/64.0f,     // Top
            16.0f/64.0f, 0.0f/64.0f, 24.0f/64.0f, 8.0f/64.0f,    // Bottom
            0.0f/64.0f, 8.0f/64.0f, 8.0f/64.0f, 16.0f/64.0f,     // Right
            16.0f/64.0f, 8.0f/64.0f, 24.0f/64.0f, 16.0f/64.0f);  // Left

        int[] indices = createCubeIndices();

        headVaoId = glGenVertexArrays();
        headVboId = glGenBuffers();
        headEboId = glGenBuffers();
        uploadMeshData(headVaoId, headVboId, headEboId, vertices, indices);
    }

    private void createBody() {
        // Body is 8x12x4 pixels
        float width = 0.5f;
        float height = 0.75f;
        float depth = 0.25f;

        // UV coordinates for body
        float[] vertices = createCubeVertices(width, height, depth,
            20.0f/64.0f, 20.0f/64.0f, 28.0f/64.0f, 32.0f/64.0f,  // Front
            32.0f/64.0f, 20.0f/64.0f, 40.0f/64.0f, 32.0f/64.0f,  // Back
            20.0f/64.0f, 16.0f/64.0f, 28.0f/64.0f, 20.0f/64.0f,  // Top
            28.0f/64.0f, 16.0f/64.0f, 36.0f/64.0f, 20.0f/64.0f,  // Bottom
            16.0f/64.0f, 20.0f/64.0f, 20.0f/64.0f, 32.0f/64.0f,  // Right
            28.0f/64.0f, 20.0f/64.0f, 32.0f/64.0f, 32.0f/64.0f); // Left

        int[] indices = createCubeIndices();

        bodyVaoId = glGenVertexArrays();
        bodyVboId = glGenBuffers();
        bodyEboId = glGenBuffers();
        uploadMeshData(bodyVaoId, bodyVboId, bodyEboId, vertices, indices);
    }

    private void createRightArm() {
        // Arm is 4x12x4 pixels
        float width = 0.25f;
        float height = 0.75f;
        float depth = 0.25f;

        // UV coordinates for right arm
        float[] vertices = createCubeVertices(width, height, depth,
            44.0f/64.0f, 20.0f/64.0f, 48.0f/64.0f, 32.0f/64.0f,  // Front
            52.0f/64.0f, 20.0f/64.0f, 56.0f/64.0f, 32.0f/64.0f,  // Back
            44.0f/64.0f, 16.0f/64.0f, 48.0f/64.0f, 20.0f/64.0f,  // Top
            48.0f/64.0f, 16.0f/64.0f, 52.0f/64.0f, 20.0f/64.0f,  // Bottom
            40.0f/64.0f, 20.0f/64.0f, 44.0f/64.0f, 32.0f/64.0f,  // Right
            48.0f/64.0f, 20.0f/64.0f, 52.0f/64.0f, 32.0f/64.0f); // Left

        int[] indices = createCubeIndices();

        rightArmVaoId = glGenVertexArrays();
        rightArmVboId = glGenBuffers();
        rightArmEboId = glGenBuffers();
        uploadMeshData(rightArmVaoId, rightArmVboId, rightArmEboId, vertices, indices);
    }

    private void createLeftArm() {
        // Mirror of right arm
        float width = 0.25f;
        float height = 0.75f;
        float depth = 0.25f;

        // UV coordinates for left arm (using right arm texture, just mirrored)
        float[] vertices = createCubeVertices(width, height, depth,
            44.0f/64.0f, 20.0f/64.0f, 48.0f/64.0f, 32.0f/64.0f,  // Front
            52.0f/64.0f, 20.0f/64.0f, 56.0f/64.0f, 32.0f/64.0f,  // Back
            44.0f/64.0f, 16.0f/64.0f, 48.0f/64.0f, 20.0f/64.0f,  // Top
            48.0f/64.0f, 16.0f/64.0f, 52.0f/64.0f, 20.0f/64.0f,  // Bottom
            40.0f/64.0f, 20.0f/64.0f, 44.0f/64.0f, 32.0f/64.0f,  // Right
            48.0f/64.0f, 20.0f/64.0f, 52.0f/64.0f, 32.0f/64.0f); // Left

        int[] indices = createCubeIndices();

        leftArmVaoId = glGenVertexArrays();
        leftArmVboId = glGenBuffers();
        leftArmEboId = glGenBuffers();
        uploadMeshData(leftArmVaoId, leftArmVboId, leftArmEboId, vertices, indices);
    }

    private void createRightLeg() {
        // Leg is 4x12x4 pixels
        float width = 0.25f;
        float height = 0.75f;
        float depth = 0.25f;

        // UV coordinates for right leg
        float[] vertices = createCubeVertices(width, height, depth,
            4.0f/64.0f, 20.0f/64.0f, 8.0f/64.0f, 32.0f/64.0f,    // Front
            12.0f/64.0f, 20.0f/64.0f, 16.0f/64.0f, 32.0f/64.0f,  // Back
            4.0f/64.0f, 16.0f/64.0f, 8.0f/64.0f, 20.0f/64.0f,    // Top
            8.0f/64.0f, 16.0f/64.0f, 12.0f/64.0f, 20.0f/64.0f,   // Bottom
            0.0f/64.0f, 20.0f/64.0f, 4.0f/64.0f, 32.0f/64.0f,    // Right
            8.0f/64.0f, 20.0f/64.0f, 12.0f/64.0f, 32.0f/64.0f);  // Left

        int[] indices = createCubeIndices();

        rightLegVaoId = glGenVertexArrays();
        rightLegVboId = glGenBuffers();
        rightLegEboId = glGenBuffers();
        uploadMeshData(rightLegVaoId, rightLegVboId, rightLegEboId, vertices, indices);
    }

    private void createLeftLeg() {
        // Mirror of right leg
        float width = 0.25f;
        float height = 0.75f;
        float depth = 0.25f;

        // UV coordinates for left leg (using right leg texture, mirrored)
        float[] vertices = createCubeVertices(width, height, depth,
            4.0f/64.0f, 20.0f/64.0f, 8.0f/64.0f, 32.0f/64.0f,    // Front
            12.0f/64.0f, 20.0f/64.0f, 16.0f/64.0f, 32.0f/64.0f,  // Back
            4.0f/64.0f, 16.0f/64.0f, 8.0f/64.0f, 20.0f/64.0f,    // Top
            8.0f/64.0f, 16.0f/64.0f, 12.0f/64.0f, 20.0f/64.0f,   // Bottom
            0.0f/64.0f, 20.0f/64.0f, 4.0f/64.0f, 32.0f/64.0f,    // Right
            8.0f/64.0f, 20.0f/64.0f, 12.0f/64.0f, 32.0f/64.0f);  // Left

        int[] indices = createCubeIndices();

        leftLegVaoId = glGenVertexArrays();
        leftLegVboId = glGenBuffers();
        leftLegEboId = glGenBuffers();
        uploadMeshData(leftLegVaoId, leftLegVboId, leftLegEboId, vertices, indices);
    }

    private float[] createCubeVertices(float width, float height, float depth,
                                      float frontU1, float frontV1, float frontU2, float frontV2,
                                      float backU1, float backV1, float backU2, float backV2,
                                      float topU1, float topV1, float topU2, float topV2,
                                      float bottomU1, float bottomV1, float bottomU2, float bottomV2,
                                      float rightU1, float rightV1, float rightU2, float rightV2,
                                      float leftU1, float leftV1, float leftU2, float leftV2) {

        float hw = width / 2.0f;
        float hh = height / 2.0f;
        float hd = depth / 2.0f;

        return new float[] {
            // Front face - 4 vertices (x,y,z,u,v,nx,ny,nz,light,tint)
            -hw, -hh, hd,  frontU1, frontV2, 0, 0, 1, 1, 0,
             hw, -hh, hd,  frontU2, frontV2, 0, 0, 1, 1, 0,
             hw,  hh, hd,  frontU2, frontV1, 0, 0, 1, 1, 0,
            -hw,  hh, hd,  frontU1, frontV1, 0, 0, 1, 1, 0,

            // Back face
            -hw, -hh, -hd, backU2, backV2, 0, 0, -1, 1, 0,
             hw, -hh, -hd, backU1, backV2, 0, 0, -1, 1, 0,
             hw,  hh, -hd, backU1, backV1, 0, 0, -1, 1, 0,
            -hw,  hh, -hd, backU2, backV1, 0, 0, -1, 1, 0,

            // Top face
            -hw, hh, -hd, topU1, topV2, 0, 1, 0, 1, 0,
             hw, hh, -hd, topU2, topV2, 0, 1, 0, 1, 0,
             hw, hh,  hd, topU2, topV1, 0, 1, 0, 1, 0,
            -hw, hh,  hd, topU1, topV1, 0, 1, 0, 1, 0,

            // Bottom face
            -hw, -hh, -hd, bottomU1, bottomV1, 0, -1, 0, 1, 0,
             hw, -hh, -hd, bottomU2, bottomV1, 0, -1, 0, 1, 0,
             hw, -hh,  hd, bottomU2, bottomV2, 0, -1, 0, 1, 0,
            -hw, -hh,  hd, bottomU1, bottomV2, 0, -1, 0, 1, 0,

            // Right face
            hw, -hh, -hd, rightU2, rightV2, 1, 0, 0, 1, 0,
            hw, -hh,  hd, rightU1, rightV2, 1, 0, 0, 1, 0,
            hw,  hh,  hd, rightU1, rightV1, 1, 0, 0, 1, 0,
            hw,  hh, -hd, rightU2, rightV1, 1, 0, 0, 1, 0,

            // Left face
            -hw, -hh, -hd, leftU1, leftV2, -1, 0, 0, 1, 0,
            -hw, -hh,  hd, leftU2, leftV2, -1, 0, 0, 1, 0,
            -hw,  hh,  hd, leftU2, leftV1, -1, 0, 0, 1, 0,
            -hw,  hh, -hd, leftU1, leftV1, -1, 0, 0, 1, 0
        };
    }

    private int[] createCubeIndices() {
        return new int[] {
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
    }

    private void uploadMeshData(int vaoId, int vboId, int eboId, float[] vertices, int[] indices) {
        FloatBuffer verticesBuffer = null;
        IntBuffer indicesBuffer = null;

        try {
            glBindVertexArray(vaoId);

            // Upload vertices
            verticesBuffer = MemoryUtil.memAllocFloat(vertices.length);
            verticesBuffer.put(vertices).flip();
            glBindBuffer(GL_ARRAY_BUFFER, vboId);
            glBufferData(GL_ARRAY_BUFFER, verticesBuffer, GL_STATIC_DRAW);

            // Set vertex attributes (10 floats per vertex)
            glEnableVertexAttribArray(0);
            glVertexAttribPointer(0, 3, GL_FLOAT, false, 10 * Float.BYTES, 0); // Position

            glEnableVertexAttribArray(1);
            glVertexAttribPointer(1, 2, GL_FLOAT, false, 10 * Float.BYTES, 3 * Float.BYTES); // UV

            glEnableVertexAttribArray(2);
            glVertexAttribPointer(2, 3, GL_FLOAT, false, 10 * Float.BYTES, 5 * Float.BYTES); // Normal

            glEnableVertexAttribArray(3);
            glVertexAttribPointer(3, 1, GL_FLOAT, false, 10 * Float.BYTES, 8 * Float.BYTES); // Light

            glEnableVertexAttribArray(4);
            glVertexAttribPointer(4, 1, GL_FLOAT, false, 10 * Float.BYTES, 9 * Float.BYTES); // Tint

            // Upload indices
            indicesBuffer = MemoryUtil.memAllocInt(indices.length);
            indicesBuffer.put(indices).flip();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, eboId);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_STATIC_DRAW);

            glBindVertexArray(0);

        } finally {
            if (verticesBuffer != null) MemoryUtil.memFree(verticesBuffer);
            if (indicesBuffer != null) MemoryUtil.memFree(indicesBuffer);
        }
    }

    public void render(Player player, Camera camera, Matrix4f viewMatrix, Matrix4f projectionMatrix) {
        // Don't render in first person
        if (camera != null && camera.getMode() == Camera.Mode.FIRST_PERSON) {
            return;
        }

        shader.bind();
        shader.setUniform("projectionMatrix", projectionMatrix);
        shader.setUniform("viewMatrix", viewMatrix);
        shader.setUniform("texture_sampler", 0);

        // Bind player texture
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, textureId);

        // Calculate player position and rotation
        Vector3f playerPos = player.getPosition();
        float playerYaw = player.getRotation().y;

        // Update animations
        updateAnimations(player);

        // Render each body part with appropriate transformations
        renderHead(playerPos, playerYaw, player.getRotation().x);
        renderBody(playerPos, playerYaw);
        renderRightArm(playerPos, playerYaw);
        renderLeftArm(playerPos, playerYaw);
        renderRightLeg(playerPos, playerYaw);
        renderLeftLeg(playerPos, playerYaw);

        shader.unbind();
    }

    private void updateAnimations(Player player) {
        // Update walk animation based on player movement
        if (player.isMoving()) {
            walkAnimation += 0.15f;
        } else {
            walkAnimation = 0;
        }

        // Update arm swing for mining
        if (player.getMiningProgress() > 0) {
            armSwingAnimation = (float)Math.sin(player.getMiningProgress() * Math.PI * 8) * 30;
        } else {
            armSwingAnimation = 0;
        }
    }

    private void renderHead(Vector3f pos, float yaw, float pitch) {
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(pos.x, pos.y + 1.625f, pos.z);  // Raised head position
        modelMatrix.rotateY((float)Math.toRadians(-yaw));
        modelMatrix.rotateX((float)Math.toRadians(pitch));

        shader.setUniform("modelMatrix", modelMatrix);

        glBindVertexArray(headVaoId);
        glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    private void renderBody(Vector3f pos, float yaw) {
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(pos.x, pos.y + 1.125f, pos.z);  // Adjusted to connect with head
        modelMatrix.rotateY((float)Math.toRadians(-yaw));

        shader.setUniform("modelMatrix", modelMatrix);

        glBindVertexArray(bodyVaoId);
        glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    private void renderRightArm(Vector3f pos, float yaw) {
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(pos.x, pos.y + 1.125f, pos.z);  // Same height as body top
        modelMatrix.rotateY((float)Math.toRadians(-yaw));
        modelMatrix.translate(-0.375f, 0, 0);

        // Apply arm swing animation
        float swing = (float)Math.sin(walkAnimation) * 30 + armSwingAnimation;
        modelMatrix.rotateX((float)Math.toRadians(swing));

        shader.setUniform("modelMatrix", modelMatrix);

        glBindVertexArray(rightArmVaoId);
        glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    private void renderLeftArm(Vector3f pos, float yaw) {
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(pos.x, pos.y + 1.125f, pos.z);  // Same height as body top
        modelMatrix.rotateY((float)Math.toRadians(-yaw));
        modelMatrix.translate(0.375f, 0, 0);

        // Apply opposite arm swing
        float swing = (float)Math.sin(-walkAnimation) * 30;
        modelMatrix.rotateX((float)Math.toRadians(swing));

        shader.setUniform("modelMatrix", modelMatrix);

        glBindVertexArray(leftArmVaoId);
        glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    private void renderRightLeg(Vector3f pos, float yaw) {
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(pos.x, pos.y + 0.375f, pos.z);
        modelMatrix.rotateY((float)Math.toRadians(-yaw));
        modelMatrix.translate(-0.125f, 0, 0);

        // Apply leg swing animation
        float swing = (float)Math.sin(-walkAnimation) * 30;
        modelMatrix.rotateX((float)Math.toRadians(swing));

        shader.setUniform("modelMatrix", modelMatrix);

        glBindVertexArray(rightLegVaoId);
        glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    private void renderLeftLeg(Vector3f pos, float yaw) {
        Matrix4f modelMatrix = new Matrix4f();
        modelMatrix.translate(pos.x, pos.y + 0.375f, pos.z);
        modelMatrix.rotateY((float)Math.toRadians(-yaw));
        modelMatrix.translate(0.125f, 0, 0);

        // Apply opposite leg swing
        float swing = (float)Math.sin(walkAnimation) * 30;
        modelMatrix.rotateX((float)Math.toRadians(swing));

        shader.setUniform("modelMatrix", modelMatrix);

        glBindVertexArray(leftLegVaoId);
        glDrawElements(GL_TRIANGLES, 36, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    public void cleanup() {
        // Clean up all VAOs, VBOs, and EBOs
        glDeleteVertexArrays(headVaoId);
        glDeleteVertexArrays(bodyVaoId);
        glDeleteVertexArrays(rightArmVaoId);
        glDeleteVertexArrays(leftArmVaoId);
        glDeleteVertexArrays(rightLegVaoId);
        glDeleteVertexArrays(leftLegVaoId);

        glDeleteBuffers(headVboId);
        glDeleteBuffers(bodyVboId);
        glDeleteBuffers(rightArmVboId);
        glDeleteBuffers(leftArmVboId);
        glDeleteBuffers(rightLegVboId);
        glDeleteBuffers(leftLegVboId);

        glDeleteBuffers(headEboId);
        glDeleteBuffers(bodyEboId);
        glDeleteBuffers(rightArmEboId);
        glDeleteBuffers(leftArmEboId);
        glDeleteBuffers(rightLegEboId);
        glDeleteBuffers(leftLegEboId);

        glDeleteTextures(textureId);
    }
}