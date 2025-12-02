package com.minecraft.gui;

import com.minecraft.render.ShaderProgram;

public class GuiShader extends ShaderProgram {

    private static final String VERTEX_SHADER = """
        #version 330

        layout (location=0) in vec3 position;
        layout (location=1) in vec2 texCoord;
        layout (location=2) in vec4 color;

        out vec2 outTexCoord;
        out vec4 outColor;

        uniform mat4 projectionMatrix;

        void main() {
            gl_Position = projectionMatrix * vec4(position, 1.0);
            outTexCoord = texCoord;
            outColor = color;
        }
        """;

    private static final String FRAGMENT_SHADER = """
        #version 330

        in vec2 outTexCoord;
        in vec4 outColor;

        out vec4 fragColor;

        uniform sampler2D texture_sampler;
        uniform int useTexture;

        void main() {
            if (useTexture > 0) {
                vec4 textureColor = texture(texture_sampler, outTexCoord);
                fragColor = textureColor * outColor;
            } else {
                // Use solid color only
                fragColor = outColor;
            }

            // Discard fully transparent pixels
            if (fragColor.a < 0.01) {
                discard;
            }
        }
        """;

    public GuiShader() throws Exception {
        super();
        createVertexShader(VERTEX_SHADER);
        createFragmentShader(FRAGMENT_SHADER);
        link();

        // Create uniforms
        createUniform("projectionMatrix");
        createUniform("texture_sampler");
        createUniform("useTexture");
    }
}