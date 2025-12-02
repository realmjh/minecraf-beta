package com.minecraft.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class SkyboxRenderer {

    private int vaoId;
    private int vboId;
    private ShaderProgram skyShader;

    public SkyboxRenderer() {
        try {
            init();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void init() throws Exception {
        // Create skybox mesh (a large cube)
        float size = 500.0f;
        float[] vertices = {
            // Back face
            -size, -size, -size,
             size, -size, -size,
             size,  size, -size,
            -size,  size, -size,
            // Front face
            -size, -size,  size,
            -size,  size,  size,
             size,  size,  size,
             size, -size,  size,
            // Left face
            -size,  size,  size,
            -size,  size, -size,
            -size, -size, -size,
            -size, -size,  size,
            // Right face
             size,  size,  size,
             size, -size,  size,
             size, -size, -size,
             size,  size, -size,
            // Top face
            -size,  size,  size,
             size,  size,  size,
             size,  size, -size,
            -size,  size, -size,
            // Bottom face
            -size, -size,  size,
            -size, -size, -size,
             size, -size, -size,
             size, -size,  size
        };

        // Create VAO and VBO
        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);

        vboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vboId);
        glBufferData(GL_ARRAY_BUFFER, vertices, GL_STATIC_DRAW);

        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(0);

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);

        // Create sky shader
        skyShader = new ShaderProgram();
        skyShader.createVertexShader("""
            #version 330

            layout (location=0) in vec3 position;

            out vec3 vertexPos;

            uniform mat4 projectionMatrix;
            uniform mat4 viewMatrix;

            void main() {
                mat4 viewNoTranslation = mat4(mat3(viewMatrix));
                vec4 pos = projectionMatrix * viewNoTranslation * vec4(position, 1.0);
                gl_Position = pos.xyww;
                vertexPos = position;
            }
            """);

        skyShader.createFragmentShader("""
            #version 330

            in vec3 vertexPos;
            out vec4 fragColor;

            uniform vec3 skyColorTop;
            uniform vec3 skyColorHorizon;
            uniform vec3 sunDirection;
            uniform float time;

            void main() {
                vec3 direction = normalize(vertexPos);
                float height = direction.y;

                // Sky gradient
                vec3 skyColor = mix(skyColorHorizon, skyColorTop, max(0.0, height));

                // Sun
                float sunSize = 0.03;
                float sunIntensity = max(0.0, 1.0 - length(direction - sunDirection) / sunSize);
                sunIntensity = pow(sunIntensity, 3.0);
                vec3 sunColor = vec3(1.0, 0.9, 0.6);
                skyColor = mix(skyColor, sunColor, sunIntensity);

                // Simple clouds using noise
                float cloudNoise = sin(vertexPos.x * 0.01 + time * 0.0001) *
                                  cos(vertexPos.z * 0.01 + time * 0.0001);
                float cloudFactor = smoothstep(0.4, 0.6, height) * max(0.0, cloudNoise) * 0.3;
                skyColor = mix(skyColor, vec3(1.0), cloudFactor);

                fragColor = vec4(skyColor, 1.0);
            }
            """);

        skyShader.link();

        skyShader.createUniform("projectionMatrix");
        skyShader.createUniform("viewMatrix");
        skyShader.createUniform("skyColorTop");
        skyShader.createUniform("skyColorHorizon");
        skyShader.createUniform("sunDirection");
        skyShader.createUniform("time");
    }

    public void render(Matrix4f viewMatrix, Matrix4f projectionMatrix, float time, float sunAngle) {
        skyShader.bind();

        // Calculate sun direction based on time
        float sunRadians = (float) Math.toRadians(sunAngle);
        Vector3f sunDirection = new Vector3f(
            (float) Math.cos(sunRadians),
            (float) Math.sin(sunRadians),
            0.0f
        );

        // Calculate sky colors based on time of day
        Vector3f skyColorTop;
        Vector3f skyColorHorizon;

        float normalizedTime = (time % 24000) / 24000.0f;
        if (normalizedTime < 0.25f || normalizedTime > 0.75f) {
            // Night
            skyColorTop = new Vector3f(0.01f, 0.01f, 0.05f);
            skyColorHorizon = new Vector3f(0.02f, 0.02f, 0.1f);
        } else if (normalizedTime < 0.3f || normalizedTime > 0.7f) {
            // Dawn/Dusk
            skyColorTop = new Vector3f(0.4f, 0.5f, 0.7f);
            skyColorHorizon = new Vector3f(1.0f, 0.6f, 0.4f);
        } else {
            // Day
            skyColorTop = new Vector3f(0.529f, 0.808f, 0.922f);
            skyColorHorizon = new Vector3f(0.7f, 0.85f, 1.0f);
        }

        skyShader.setUniform("projectionMatrix", projectionMatrix);
        skyShader.setUniform("viewMatrix", viewMatrix);
        skyShader.setUniform("skyColorTop", skyColorTop);
        skyShader.setUniform("skyColorHorizon", skyColorHorizon);
        skyShader.setUniform("sunDirection", sunDirection);
        skyShader.setUniform("time", time);

        glBindVertexArray(vaoId);
        glDrawArrays(GL_QUADS, 0, 24);
        glBindVertexArray(0);

        skyShader.unbind();
    }

    public void cleanup() {
        if (skyShader != null) {
            skyShader.cleanup();
        }
        glDisableVertexAttribArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(vboId);
        glBindVertexArray(0);
        glDeleteVertexArrays(vaoId);
    }
}