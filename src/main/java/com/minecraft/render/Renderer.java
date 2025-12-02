package com.minecraft.render;

import com.minecraft.engine.Window;
import com.minecraft.entity.Player;
import com.minecraft.gui.GuiManager;
import com.minecraft.world.Chunk;
import com.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;

public class Renderer {

    private final Window window;
    private ShaderProgram shaderProgram;
    private Camera camera;
    private ChunkRenderer chunkRenderer;
    private SkyboxRenderer skyboxRenderer;
    private TextureAtlas textureAtlas;
    private FirstPersonHandRenderer handRenderer;
    private BlockBreakRenderer blockBreakRenderer;
    private BlockSelectionRenderer blockSelectionRenderer;
    private PlayerModelRenderer playerModelRenderer;

    // Matrices
    private Matrix4f projectionMatrix;
    private Matrix4f viewMatrix;

    // Settings
    private float fov = 70.0f;
    private float nearPlane = 0.1f;
    private float farPlane = 1000.0f;
    private int renderDistance = 8; // chunks

    // Stats
    private int chunksRendered = 0;
    private int trianglesRendered = 0;

    // FPS tracking
    private int fps = 0;
    private int frameCount = 0;
    private double lastFpsTime = 0;

    public Renderer(Window window) {
        this.window = window;
        this.camera = new Camera();
    }

    public void init() throws Exception {
        // Set clear color to Minecraft sky blue #7ea8ff
        glClearColor(0.494f, 0.659f, 1.0f, 1.0f);

        // Enable OpenGL features
        glEnable(GL_DEPTH_TEST);

        // OPTIMIZATION: Enable face culling to skip rendering back faces
        // This roughly doubles rendering performance by culling ~50% of faces
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
        glFrontFace(GL_CW);  // Clockwise winding for front faces (matches mesh generation)

        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Load shaders
        shaderProgram = new ShaderProgram();
        shaderProgram.createVertexShader(loadResource("/shaders/vertex.glsl"));
        shaderProgram.createFragmentShader(loadResource("/shaders/fragment.glsl"));
        shaderProgram.link();

        // Create uniforms
        shaderProgram.createUniform("projectionMatrix");
        shaderProgram.createUniform("viewMatrix");
        shaderProgram.createUniform("modelMatrix");
        shaderProgram.createUniform("texture_sampler");
        shaderProgram.createUniform("fogColor");
        shaderProgram.createUniform("skyLight");
        shaderProgram.createUniform("viewDistance");

        // Initialize texture atlas
        textureAtlas = new TextureAtlas();
        textureAtlas.loadTextures();

        // Initialize renderers
        chunkRenderer = new ChunkRenderer(textureAtlas);
        skyboxRenderer = new SkyboxRenderer();
        handRenderer = new FirstPersonHandRenderer(textureAtlas);
        blockBreakRenderer = new BlockBreakRenderer(textureAtlas);
        blockSelectionRenderer = new BlockSelectionRenderer();
        playerModelRenderer = new PlayerModelRenderer(shaderProgram);

        // Create projection matrix
        updateProjectionMatrix();
    }

    public void render(Window window, World world, Player player, GuiManager guiManager) {
        clear();

        // Reset stats
        chunksRendered = 0;
        trianglesRendered = 0;

        // Update FPS counter
        updateFPS();

        // Update camera from player
        camera.updateFromPlayer(player);
        viewMatrix = camera.getViewMatrix();

        // CRITICAL: Ensure depth test is enabled before 3D rendering
        glEnable(GL_DEPTH_TEST);
        glDepthFunc(GL_LESS);
        glDepthMask(true);

        // Render 3D world
        render3D(world, player);

        // Render 2D GUI
        render2D(guiManager, player, world);
    }

    private void updateFPS() {
        frameCount++;
        double currentTime = System.nanoTime() / 1_000_000_000.0;
        if (lastFpsTime == 0) {
            lastFpsTime = currentTime;
        }
        if (currentTime - lastFpsTime >= 1.0) {
            fps = frameCount;
            frameCount = 0;
            lastFpsTime = currentTime;
        }
    }

    private void render3D(World world, Player player) {
        // CRITICAL: Render skybox FIRST (background layer)
        // This must be done before other rendering to establish the background
        renderSkybox(world);

        // Use main shader program
        shaderProgram.bind();

        // OPTIMIZATION: Set all uniforms once before rendering
        shaderProgram.setUniform("projectionMatrix", projectionMatrix);
        shaderProgram.setUniform("viewMatrix", viewMatrix);
        shaderProgram.setUniform("texture_sampler", 0);
        shaderProgram.setUniform("fogColor", new Vector3f(0.494f, 0.659f, 1.0f)); // Minecraft sky blue #7ea8ff
        shaderProgram.setUniform("viewDistance", (float) renderDistance * World.CHUNK_SIZE);

        // Calculate sky light based on time
        float skyLight = world.getSkyBrightness();
        shaderProgram.setUniform("skyLight", skyLight);

        // OPTIMIZATION: Bind texture atlas once for all chunks
        // This avoids expensive state changes during chunk rendering
        textureAtlas.bind(0);

        // Render chunks
        renderChunks(world);

        // Render player model in third person
        if (camera.getMode() != Camera.Mode.FIRST_PERSON) {
            playerModelRenderer.render(player, camera, viewMatrix, projectionMatrix);
        }

        // Render block breaking overlay
        // Render block selection highlight
        blockSelectionRenderer.render(player, world, projectionMatrix, viewMatrix);

        // Render block breaking animation
        blockBreakRenderer.renderBreakingBlock(player, world, projectionMatrix, viewMatrix);

        // Unbind shader
        shaderProgram.unbind();

        // CRITICAL: Render player hand LAST (foreground layer, only in first person)
        // This ensures the hand is always visible in front of everything else
        if (camera.getMode() == Camera.Mode.FIRST_PERSON) {
            renderHand(player);
        }
    }

    private void renderChunks(World world) {
        Matrix4f modelMatrix = new Matrix4f();

        // Frustum culling - significantly improves performance
        Frustum frustum = new Frustum(projectionMatrix, viewMatrix);

        for (Chunk chunk : world.getLoadedChunks()) {
            // OPTIMIZATION: Frustum culling - skip chunks not visible in camera view
            if (!frustum.isChunkInFrustum(chunk)) {
                continue;
            }

            // OPTIMIZATION: Chunk mesh caching - only rebuild when blocks change
            if (chunk.isDirty() || chunk.getMesh() == null) {
                // Clean up old mesh to prevent memory leaks
                if (chunk.getMesh() != null) {
                    chunk.getMesh().cleanup();
                }

                ChunkMesh mesh = chunkRenderer.buildChunkMesh(chunk, world);
                chunk.setMesh(mesh);
                chunk.setDirty(false);
            }

            ChunkMesh mesh = chunk.getMesh();
            if (mesh != null && mesh.getVertexCount() > 0) {
                // OPTIMIZATION: Reuse model matrix instead of creating new one
                modelMatrix.identity();
                modelMatrix.translate(chunk.getWorldX(), 0, chunk.getWorldZ());
                shaderProgram.setUniform("modelMatrix", modelMatrix);

                // Render chunk
                mesh.render();

                chunksRendered++;
                trianglesRendered += mesh.getVertexCount() / 3;
            }
        }
    }

    private void renderSkybox(World world) {
        // Disable depth writing for skybox but keep depth testing
        glDepthMask(false);
        glDepthFunc(GL_LEQUAL); // Allow skybox to render behind everything

        skyboxRenderer.render(viewMatrix, projectionMatrix, world.getTime(), world.getSunAngle());

        // Re-enable depth writing and reset depth function
        glDepthMask(true);
        glDepthFunc(GL_LESS);
    }

    private void renderHand(Player player) {
        // CRITICAL: Clear only the depth buffer for the hand layer
        // This ensures the hand renders in front without interfering with world geometry
        // Use glDepthFunc instead of glClear to avoid blocking the pipeline
        glDepthFunc(GL_ALWAYS);
        glDepthMask(false);

        // Update hand animation
        handRenderer.update(0.016f); // Assume 60 FPS for now

        // Render the hand with its own projection matrix
        handRenderer.render(player, projectionMatrix);

        // CRITICAL: Restore depth testing state
        glDepthFunc(GL_LESS);
        glDepthMask(true);
    }

    private void render2D(GuiManager guiManager, Player player, World world) {
        // Disable depth test for GUI
        glDisable(GL_DEPTH_TEST);

        // Render GUI
        guiManager.render(player, world, true);

        // Re-enable depth test
        glEnable(GL_DEPTH_TEST);
    }

    private void clear() {
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }

    public void onWindowResize(Window window) {
        glViewport(0, 0, window.getWidth(), window.getHeight());
        updateProjectionMatrix();
    }

    private void updateProjectionMatrix() {
        float aspectRatio = (float) window.getWidth() / window.getHeight();
        projectionMatrix = new Matrix4f().perspective(
            (float) Math.toRadians(fov),
            aspectRatio,
            nearPlane,
            farPlane
        );
    }

    private String loadResource(String fileName) throws Exception {
        // For now, return hardcoded shaders
        if (fileName.equals("/shaders/vertex.glsl")) {
            return """
                #version 330

                layout (location=0) in vec3 position;
                layout (location=1) in vec2 texCoord;
                layout (location=2) in vec3 normal;
                layout (location=3) in float light;
                layout (location=4) in float colorTint;

                out vec2 outTexCoord;
                out vec3 outNormal;
                out vec3 fragPos;
                out float outLight;
                out float outColorTint;
                out float fogFactor;

                uniform mat4 projectionMatrix;
                uniform mat4 viewMatrix;
                uniform mat4 modelMatrix;
                uniform float viewDistance;

                void main() {
                    vec4 worldPos = modelMatrix * vec4(position, 1.0);
                    vec4 viewPos = viewMatrix * worldPos;
                    gl_Position = projectionMatrix * viewPos;

                    fragPos = worldPos.xyz;
                    outTexCoord = texCoord;
                    outNormal = normalize((modelMatrix * vec4(normal, 0.0)).xyz);
                    outLight = light;
                    outColorTint = colorTint;

                    // Calculate fog
                    float distance = length(viewPos.xyz);
                    fogFactor = 1.0 - clamp(distance / viewDistance, 0.0, 1.0);
                }
                """;
        } else if (fileName.equals("/shaders/fragment.glsl")) {
            return """
                #version 330

                in vec2 outTexCoord;
                in vec3 outNormal;
                in vec3 fragPos;
                in float outLight;
                in float outColorTint;
                in float fogFactor;

                out vec4 fragColor;

                uniform sampler2D texture_sampler;
                uniform vec3 fogColor;
                uniform float skyLight;

                void main() {
                    vec4 textureColor = texture(texture_sampler, outTexCoord);

                    // Discard transparent pixels
                    if (textureColor.a < 0.1) {
                        discard;
                    }

                    // Apply color tints based on block type
                    if (outColorTint > 1.5) {
                        // Leaf tint (colorTint = 2.0)
                        vec3 leafTint = vec3(0.4, 0.7, 0.3);  // Nice forest green for leaves
                        textureColor.rgb = textureColor.rgb * leafTint;
                    } else if (outColorTint > 0.5) {
                        // Grass tint (colorTint = 1.0)
                        vec3 grassTint = vec3(0.5, 0.8, 0.3);  // Brighter green for grass
                        textureColor.rgb = textureColor.rgb * grassTint;
                    }

                    // Basic lighting - increased ambient for better visibility
                    float ambientStrength = 0.6;
                    vec3 ambient = ambientStrength * vec3(1.0);

                    // Directional light (sun)
                    vec3 lightDir = normalize(vec3(0.5, 1.0, 0.3));
                    float diff = max(dot(outNormal, lightDir), 0.0);
                    vec3 diffuse = diff * vec3(1.0) * skyLight;

                    // Combine lighting - improved calculation
                    float lightLevel = max(outLight, 0.7) * max(skyLight, 0.7);
                    vec3 lighting = ambient + (diffuse * lightLevel);
                    lighting = max(lighting, vec3(0.5)); // Increased minimum brightness

                    vec3 finalColor = textureColor.rgb * lighting;

                    // Apply fog
                    finalColor = mix(fogColor, finalColor, fogFactor);

                    fragColor = vec4(finalColor, textureColor.a);
                }
                """;
        }
        return "";
    }

    public void cleanup() {
        if (shaderProgram != null) {
            shaderProgram.cleanup();
        }
        if (chunkRenderer != null) {
            chunkRenderer.cleanup();
        }
        if (skyboxRenderer != null) {
            skyboxRenderer.cleanup();
        }
        if (handRenderer != null) {
            handRenderer.cleanup();
        }
        if (blockBreakRenderer != null) {
            blockBreakRenderer.cleanup();
        }
        if (blockSelectionRenderer != null) {
            blockSelectionRenderer.cleanup();
        }
        if (playerModelRenderer != null) {
            playerModelRenderer.cleanup();
        }
        if (textureAtlas != null) {
            textureAtlas.cleanup();
        }
    }

    public int getChunksRendered() {
        return chunksRendered;
    }

    public int getTrianglesRendered() {
        return trianglesRendered;
    }

    public float getFov() {
        return fov;
    }

    public void setFov(float fov) {
        this.fov = fov;
        updateProjectionMatrix();
    }

    public int getRenderDistance() {
        return renderDistance;
    }

    public void setRenderDistance(int renderDistance) {
        this.renderDistance = Math.max(2, Math.min(16, renderDistance));
    }

    public FirstPersonHandRenderer getHandRenderer() {
        return handRenderer;
    }

    public Camera getCamera() {
        return camera;
    }

    public int getFPS() {
        return fps;
    }
}