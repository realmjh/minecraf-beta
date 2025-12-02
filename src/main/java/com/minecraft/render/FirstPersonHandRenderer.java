package com.minecraft.render;

import com.minecraft.entity.Player;
import com.minecraft.block.BlockType;
import org.joml.Matrix4f;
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

public class FirstPersonHandRenderer {

    private int vaoId;
    private int vboId;
    private int eboId;
    private int vertexCount;

    private float swingProgress = 0.0f;
    private boolean isSwinging = false;
    private float swingSpeed = 8.0f;  // Reduced from 15.0f for slower animation

    private final TextureAtlas textureAtlas;
    private ShaderProgram handShader;
    private int skinTextureId;

    public FirstPersonHandRenderer(TextureAtlas textureAtlas) {
        this.textureAtlas = textureAtlas;
        init();
    }

    private void init() {
        try {
            // Create a dedicated shader for the hand that renders in screen space
            handShader = new ShaderProgram();

            // Vertex shader for hand - transforms vertices to be in view space
            String vertexShader = """
                #version 330

                layout (location=0) in vec3 position;
                layout (location=1) in vec2 texCoord;
                layout (location=2) in vec3 normal;
                layout (location=3) in float light;
                layout (location=4) in float colorTint;

                out vec2 outTexCoord;
                out float outLight;

                uniform mat4 projectionMatrix;
                uniform mat4 modelMatrix;

                void main() {
                    gl_Position = projectionMatrix * modelMatrix * vec4(position, 1.0);
                    outTexCoord = texCoord;
                    outLight = light;
                }
                """;

            // Fragment shader for hand
            String fragmentShader = """
                #version 330

                in vec2 outTexCoord;
                in float outLight;

                out vec4 fragColor;

                uniform sampler2D texture_sampler;

                void main() {
                    vec4 textureColor = texture(texture_sampler, outTexCoord);
                    vec3 finalColor = textureColor.rgb * outLight;
                    fragColor = vec4(finalColor, textureColor.a);
                }
                """;

            handShader.createVertexShader(vertexShader);
            handShader.createFragmentShader(fragmentShader);
            handShader.link();

            handShader.createUniform("projectionMatrix");
            handShader.createUniform("modelMatrix");
            handShader.createUniform("texture_sampler");

        } catch (Exception e) {
            e.printStackTrace();
        }

        // Load player skin texture
        loadSkinTexture();

        // Create hand mesh
        createHandMesh();
    }

    private void loadSkinTexture() {
        try {
            BufferedImage image = ImageIO.read(new File("src/main/resources/textures/player/steve.png"));
            int width = image.getWidth();
            int height = image.getHeight();

            // Convert image to RGBA byte buffer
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

            skinTextureId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, skinTextureId);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width, height, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
            glBindTexture(GL_TEXTURE_2D, 0);
        } catch (IOException e) {
            System.err.println("Failed to load player skin texture: " + e.getMessage());
            // Create a fallback texture
            createFallbackSkinTexture();
        }
    }

    private void createFallbackSkinTexture() {
        // Create a simple flesh-colored texture as fallback
        ByteBuffer pixels = BufferUtils.createByteBuffer(4);
        pixels.put((byte)0xF0).put((byte)0xDB).put((byte)0xB4).put((byte)0xFF); // Peach color
        pixels.flip();

        skinTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, skinTextureId);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, 1, 1, 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glBindTexture(GL_TEXTURE_2D, 0);
    }

    private void createHandMesh() {
        // Create a simple arm mesh positioned for first person view - smaller and more realistic
        float armWidth = 1.0f;   // Much narrower arm
        float armHeight = 1.0f;  // Narrower height
        float armDepth = 3.0f;   // Shorter depth

        // Position in screen space (lower right corner) - more realistic positioning
        float xOffset = 3.5f;   // Right side
        float yOffset = -3.5f;  // Below center
        float zOffset = -6.0f;  // Closer to camera

        // UV coordinates for the right arm on steve.png (64x64 texture)
        // Right arm front face: pixels 44-47 (x), 20-31 (y)
        float texWidth = 64.0f;
        float texHeight = 64.0f;

        // Calculate UV coordinates for different faces of the arm
        // Using the right arm part of the Steve skin
        float armFrontU1 = 44.0f / texWidth;
        float armFrontU2 = 48.0f / texWidth;
        float armFrontV1 = 20.0f / texHeight;
        float armFrontV2 = 32.0f / texHeight;

        float armBackU1 = 52.0f / texWidth;
        float armBackU2 = 56.0f / texWidth;
        float armBackV1 = 20.0f / texHeight;
        float armBackV2 = 32.0f / texHeight;

        float armTopU1 = 44.0f / texWidth;
        float armTopU2 = 48.0f / texWidth;
        float armTopV1 = 16.0f / texHeight;
        float armTopV2 = 20.0f / texHeight;

        float armBottomU1 = 48.0f / texWidth;
        float armBottomU2 = 52.0f / texWidth;
        float armBottomV1 = 16.0f / texHeight;
        float armBottomV2 = 20.0f / texHeight;

        float armRightU1 = 40.0f / texWidth;
        float armRightU2 = 44.0f / texWidth;
        float armRightV1 = 20.0f / texHeight;
        float armRightV2 = 32.0f / texHeight;

        float armLeftU1 = 48.0f / texWidth;
        float armLeftU2 = 52.0f / texWidth;
        float armLeftV1 = 20.0f / texHeight;
        float armLeftV2 = 32.0f / texHeight;

        // Create vertices - 10 floats per vertex
        float[] vertices = {
            // Front face
            xOffset, yOffset, zOffset + armDepth,           armFrontU1, armFrontV2, 0, 0, 1, 1.0f, 0,
            xOffset + armWidth, yOffset, zOffset + armDepth,  armFrontU2, armFrontV2, 0, 0, 1, 1.0f, 0,
            xOffset + armWidth, yOffset + armHeight, zOffset + armDepth, armFrontU2, armFrontV1, 0, 0, 1, 1.0f, 0,
            xOffset, yOffset + armHeight, zOffset + armDepth, armFrontU1, armFrontV1, 0, 0, 1, 1.0f, 0,

            // Back face
            xOffset, yOffset, zOffset,                      armBackU1, armBackV2, 0, 0, -1, 0.8f, 0,
            xOffset + armWidth, yOffset, zOffset,           armBackU2, armBackV2, 0, 0, -1, 0.8f, 0,
            xOffset + armWidth, yOffset + armHeight, zOffset, armBackU2, armBackV1, 0, 0, -1, 0.8f, 0,
            xOffset, yOffset + armHeight, zOffset,          armBackU1, armBackV1, 0, 0, -1, 0.8f, 0,

            // Top face
            xOffset, yOffset + armHeight, zOffset,          armTopU1, armTopV2, 0, 1, 0, 0.9f, 0,
            xOffset + armWidth, yOffset + armHeight, zOffset, armTopU2, armTopV2, 0, 1, 0, 0.9f, 0,
            xOffset + armWidth, yOffset + armHeight, zOffset + armDepth, armTopU2, armTopV1, 0, 1, 0, 0.9f, 0,
            xOffset, yOffset + armHeight, zOffset + armDepth, armTopU1, armTopV1, 0, 1, 0, 0.9f, 0,

            // Bottom face
            xOffset, yOffset, zOffset,                      armBottomU1, armBottomV2, 0, -1, 0, 0.7f, 0,
            xOffset + armWidth, yOffset, zOffset,           armBottomU2, armBottomV2, 0, -1, 0, 0.7f, 0,
            xOffset + armWidth, yOffset, zOffset + armDepth, armBottomU2, armBottomV1, 0, -1, 0, 0.7f, 0,
            xOffset, yOffset, zOffset + armDepth,           armBottomU1, armBottomV1, 0, -1, 0, 0.7f, 0,

            // Right face
            xOffset + armWidth, yOffset, zOffset,           armRightU1, armRightV2, 1, 0, 0, 0.85f, 0,
            xOffset + armWidth, yOffset, zOffset + armDepth, armRightU2, armRightV2, 1, 0, 0, 0.85f, 0,
            xOffset + armWidth, yOffset + armHeight, zOffset + armDepth, armRightU2, armRightV1, 1, 0, 0, 0.85f, 0,
            xOffset + armWidth, yOffset + armHeight, zOffset, armRightU1, armRightV1, 1, 0, 0, 0.85f, 0,

            // Left face (inner)
            xOffset, yOffset, zOffset,                      armLeftU1, armLeftV2, -1, 0, 0, 0.75f, 0,
            xOffset, yOffset, zOffset + armDepth,           armLeftU2, armLeftV2, -1, 0, 0, 0.75f, 0,
            xOffset, yOffset + armHeight, zOffset + armDepth, armLeftU2, armLeftV1, -1, 0, 0, 0.75f, 0,
            xOffset, yOffset + armHeight, zOffset,          armLeftU1, armLeftV1, -1, 0, 0, 0.75f, 0
        };

        // Create indices
        int[] indices = {
            0, 1, 2, 0, 2, 3,       // Front
            4, 6, 5, 4, 7, 6,       // Back
            8, 9, 10, 8, 10, 11,    // Top
            12, 14, 13, 12, 15, 14, // Bottom
            16, 17, 18, 16, 18, 19, // Right
            20, 22, 21, 20, 23, 22  // Left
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

    public void render(Player player, Matrix4f projectionMatrix) {
        // Use hand shader
        handShader.bind();

        // Create model matrix for hand position and animation
        Matrix4f modelMatrix = new Matrix4f();

        // More natural rotation for first-person hand
        modelMatrix.rotateY((float) Math.toRadians(-20));  // Angle hand inward
        modelMatrix.rotateX((float) Math.toRadians(10));   // Slight upward tilt
        modelMatrix.rotateZ((float) Math.toRadians(-5));   // Slight side tilt

        // Apply swing animation
        if (isSwinging) {
            float swing = (float) Math.sin(swingProgress * Math.PI);
            modelMatrix.rotateZ((float) Math.toRadians(20 * swing));
            modelMatrix.translate(0, -2 * swing, 3 * swing);
        }

        // Apply mining animation
        if (player.getMiningProgress() > 0) {
            float shake = (float) Math.sin(player.getMiningProgress() * Math.PI * 10);
            modelMatrix.translate(shake * 0.5f, 0, 0);
        }

        // Set uniforms
        handShader.setUniform("projectionMatrix", projectionMatrix);
        handShader.setUniform("modelMatrix", modelMatrix);
        handShader.setUniform("texture_sampler", 0);

        // Bind skin texture instead of block texture atlas
        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, skinTextureId);

        // Render hand
        glBindVertexArray(vaoId);
        glDrawElements(GL_TRIANGLES, vertexCount, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);

        handShader.unbind();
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

        if (skinTextureId != 0) {
            glDeleteTextures(skinTextureId);
        }

        if (handShader != null) {
            handShader.cleanup();
        }
    }
}