package com.minecraft.render;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL30.*;

public class TextureLoader {

    public static class TextureData {
        public ByteBuffer buffer;
        public int width;
        public int height;
        public int channels;
    }

    public static TextureData loadTexture(String path) {
        TextureData data = new TextureData();

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer widthBuffer = stack.mallocInt(1);
            IntBuffer heightBuffer = stack.mallocInt(1);
            IntBuffer channelsBuffer = stack.mallocInt(1);

            // Check if file is in resources or absolute path
            String fullPath = path;
            if (!new File(path).isAbsolute()) {
                // Try to load from resources
                fullPath = TextureLoader.class.getResource(path) != null ?
                    TextureLoader.class.getResource(path).getPath() :
                    "src/main/resources" + path;
            }

            // Load image using STB
            STBImage.stbi_set_flip_vertically_on_load(false);
            data.buffer = STBImage.stbi_load(fullPath, widthBuffer, heightBuffer, channelsBuffer, 4);

            if (data.buffer == null) {
                System.err.println("Failed to load texture: " + path);
                System.err.println("STB Error: " + STBImage.stbi_failure_reason());
                return null;
            }

            data.width = widthBuffer.get();
            data.height = heightBuffer.get();
            data.channels = 4; // We force RGBA

            return data;
        }
    }

    public static void freeTextureData(TextureData data) {
        if (data != null && data.buffer != null) {
            STBImage.stbi_image_free(data.buffer);
        }
    }

    public static int loadTextureToGL(String path) {
        TextureData data = loadTexture(path);
        if (data == null) {
            return -1;
        }

        int textureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, textureId);

        // Upload texture data
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, data.width, data.height,
                     0, GL_RGBA, GL_UNSIGNED_BYTE, data.buffer);

        // Set texture parameters
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

        freeTextureData(data);

        return textureId;
    }
}