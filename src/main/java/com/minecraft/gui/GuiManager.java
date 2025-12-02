package com.minecraft.gui;

import com.minecraft.engine.Window;
import com.minecraft.entity.Player;
import com.minecraft.render.TextureAtlas;
import com.minecraft.world.World;
import com.minecraft.GameSettings;
import org.joml.Vector2f;

import static org.lwjgl.opengl.GL11.*;

public class GuiManager {

    private final Window window;
    private HUD hud;
    private boolean showDebugInfo = false;
    private MinecraftHotbarRenderer hotbarRenderer;
    private CrosshairRenderer crosshairRenderer;
    private GuiShader guiShader;
    private TextureAtlas textureAtlas;
    private GameSettings gameSettings;
    private com.minecraft.render.Renderer renderer;

    // New GUI components
    private MainMenu mainMenu;
    private PauseMenu pauseMenu;
    private OptionsMenu optionsMenu;
    private VersionOverlay versionOverlay;

    public GuiManager(Window window) {
        this.window = window;
    }

    public void init() {
        hud = new HUD();
        hud.init();

        // Initialize game settings
        gameSettings = new GameSettings();

        // Initialize GUI shader and hotbar renderer
        try {
            guiShader = new GuiShader();
            textureAtlas = new TextureAtlas();
            textureAtlas.loadTextures();
            // Use the improved hotbar renderer
            hotbarRenderer = new MinecraftHotbarRenderer(textureAtlas, guiShader);
            crosshairRenderer = new CrosshairRenderer(guiShader);

            // Initialize new GUI components
            mainMenu = new MainMenu(guiShader);
            pauseMenu = new PauseMenu(guiShader);
            optionsMenu = new OptionsMenu(guiShader, gameSettings);
            versionOverlay = new VersionOverlay(guiShader);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void update(float deltaTime, Player player, World world) {
        hud.update(deltaTime, player, world);
    }

    public void render(Player player, World world, boolean inGame) {
        // Setup 2D rendering
        // Note: Using modern OpenGL, these matrix operations are handled by shaders
        // For now, we'll skip the deprecated GL1.1 calls

        // Disable depth test for GUI
        glDisable(GL_DEPTH_TEST);
        glEnable(GL_BLEND);
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

        // Render main menu if visible
        if (mainMenu != null && mainMenu.isVisible()) {
            mainMenu.render(window);
        }

        // Render pause menu if visible
        if (pauseMenu != null && pauseMenu.isVisible()) {
            pauseMenu.render(window);
        }

        // Render options menu if visible
        if (optionsMenu != null && optionsMenu.isVisible()) {
            optionsMenu.render(window);
        }

        // Only render game HUD if in game and no menus are showing
        if (inGame && !isMenuVisible()) {
            // Render crosshair
            if (crosshairRenderer != null) {
                crosshairRenderer.render(window);
            }

            // Render HUD elements
            // Temporarily disabled - needs shader-based 2D rendering for OpenGL 3.3
            // hud.render(window, player, world, showDebugInfo);

            // Render the hotbar using shader-based rendering
            if (hotbarRenderer != null) {
                hotbarRenderer.render(window, player);
            }

            // Always render version overlay with FPS counter
            if (versionOverlay != null) {
                int fps = renderer != null ? renderer.getFPS() : 0;
                int chunksRendered = renderer != null ? renderer.getChunksRendered() : 0;
                versionOverlay.render(window, fps, chunksRendered);
            }
        }

        // Restore 3D rendering state
        glDisable(GL_BLEND);
        glEnable(GL_DEPTH_TEST);
    }

    public void toggleDebugInfo() {
        showDebugInfo = !showDebugInfo;
    }

    public boolean isShowingDebugInfo() {
        return showDebugInfo;
    }

    // Menu control methods
    public void showMainMenu() {
        if (mainMenu != null) {
            mainMenu.show();
        }
    }

    public void hideMainMenu() {
        if (mainMenu != null) {
            mainMenu.hide();
        }
    }

    public void showPauseMenu() {
        if (pauseMenu != null) {
            pauseMenu.show();
        }
    }

    public void hidePauseMenu() {
        if (pauseMenu != null) {
            pauseMenu.hide();
        }
    }

    public boolean isMenuVisible() {
        return (mainMenu != null && mainMenu.isVisible()) ||
               (pauseMenu != null && pauseMenu.isVisible()) ||
               (optionsMenu != null && optionsMenu.isVisible());
    }

    public void showOptionsMenu() {
        if (optionsMenu != null) {
            optionsMenu.show();
        }
    }

    public void hideOptionsMenu() {
        if (optionsMenu != null) {
            optionsMenu.hide();
        }
    }

    public MainMenu getMainMenu() {
        return mainMenu;
    }

    public PauseMenu getPauseMenu() {
        return pauseMenu;
    }

    public OptionsMenu getOptionsMenu() {
        return optionsMenu;
    }

    public GameSettings getGameSettings() {
        return gameSettings;
    }

    public void setRenderer(com.minecraft.render.Renderer renderer) {
        this.renderer = renderer;
        if (optionsMenu != null) {
            optionsMenu.setRenderer(renderer);
        }
    }

    public void cleanup() {
        if (hud != null) {
            hud.cleanup();
        }
        if (hotbarRenderer != null) {
            hotbarRenderer.cleanup();
        }
        if (crosshairRenderer != null) {
            crosshairRenderer.cleanup();
        }
        if (mainMenu != null) {
            mainMenu.cleanup();
        }
        if (pauseMenu != null) {
            pauseMenu.cleanup();
        }
        if (optionsMenu != null) {
            optionsMenu.cleanup();
        }
        if (versionOverlay != null) {
            versionOverlay.cleanup();
        }
        if (guiShader != null) {
            guiShader.cleanup();
        }
        if (textureAtlas != null) {
            textureAtlas.cleanup();
        }
    }

    // Inner HUD class
    private static class HUD {

        public void init() {
            // Initialize HUD resources
        }

        public void update(float deltaTime, Player player, World world) {
            // Update HUD animations
        }

        public void render(Window window, Player player, World world, boolean showDebug) {
            // Render crosshair
            renderCrosshair(window);

            // Render hotbar
            renderHotbar(window, player);

            // Render health and hunger bars
            renderHealthBar(window, player);
            renderHungerBar(window, player);

            // Render experience bar
            renderExperienceBar(window, player);

            // Render debug info if enabled
            if (showDebug) {
                renderDebugInfo(window, player, world);
            }
        }

        private void renderCrosshair(Window window) {
            int centerX = window.getWidth() / 2;
            int centerY = window.getHeight() / 2;
            int size = 10;

            glColor4f(1.0f, 1.0f, 1.0f, 0.8f);
            glLineWidth(2.0f);

            glBegin(GL_LINES);
            // Horizontal line
            glVertex2i(centerX - size, centerY);
            glVertex2i(centerX + size, centerY);
            // Vertical line
            glVertex2i(centerX, centerY - size);
            glVertex2i(centerX, centerY + size);
            glEnd();
        }

        private void renderHotbar(Window window, Player player) {
            int hotbarWidth = 182;
            int hotbarHeight = 22;
            int slotSize = 20;
            int startX = (window.getWidth() - hotbarWidth) / 2;
            int startY = window.getHeight() - hotbarHeight - 10;

            // Draw hotbar background
            glColor4f(0.2f, 0.2f, 0.2f, 0.8f);
            glBegin(GL_QUADS);
            glVertex2i(startX, startY);
            glVertex2i(startX + hotbarWidth, startY);
            glVertex2i(startX + hotbarWidth, startY + hotbarHeight);
            glVertex2i(startX, startY + hotbarHeight);
            glEnd();

            // Draw slots
            for (int i = 0; i < 9; i++) {
                int slotX = startX + 1 + i * slotSize;
                int slotY = startY + 1;

                // Highlight selected slot
                if (i == player.getSelectedHotbarSlot()) {
                    glColor4f(1.0f, 1.0f, 1.0f, 0.5f);
                } else {
                    glColor4f(0.5f, 0.5f, 0.5f, 0.3f);
                }

                glBegin(GL_QUADS);
                glVertex2i(slotX, slotY);
                glVertex2i(slotX + slotSize, slotY);
                glVertex2i(slotX + slotSize, slotY + slotSize);
                glVertex2i(slotX, slotY + slotSize);
                glEnd();

                // Draw slot border
                glColor4f(0.8f, 0.8f, 0.8f, 0.8f);
                glLineWidth(1.0f);
                glBegin(GL_LINE_LOOP);
                glVertex2i(slotX, slotY);
                glVertex2i(slotX + slotSize, slotY);
                glVertex2i(slotX + slotSize, slotY + slotSize);
                glVertex2i(slotX, slotY + slotSize);
                glEnd();
            }
        }

        private void renderHealthBar(Window window, Player player) {
            int hearts = 10;
            int heartSize = 9;
            int spacing = 8;
            int startX = (window.getWidth() - (hearts * spacing)) / 2;
            int startY = window.getHeight() - 50;

            float healthPercentage = player.getHealth() / player.getMaxHealth();
            int fullHearts = (int) (healthPercentage * hearts);

            for (int i = 0; i < hearts; i++) {
                int heartX = startX + i * spacing;
                int heartY = startY;

                if (i < fullHearts) {
                    glColor4f(1.0f, 0.0f, 0.0f, 1.0f);
                } else {
                    glColor4f(0.3f, 0.0f, 0.0f, 1.0f);
                }

                // Draw simple heart shape
                glBegin(GL_TRIANGLES);
                glVertex2i(heartX + heartSize/2, heartY + heartSize);
                glVertex2i(heartX, heartY + heartSize/3);
                glVertex2i(heartX + heartSize, heartY + heartSize/3);
                glEnd();

                glBegin(GL_QUADS);
                glVertex2i(heartX, heartY);
                glVertex2i(heartX + heartSize/2, heartY);
                glVertex2i(heartX + heartSize/2, heartY + heartSize/2);
                glVertex2i(heartX, heartY + heartSize/2);

                glVertex2i(heartX + heartSize/2, heartY);
                glVertex2i(heartX + heartSize, heartY);
                glVertex2i(heartX + heartSize, heartY + heartSize/2);
                glVertex2i(heartX + heartSize/2, heartY + heartSize/2);
                glEnd();
            }
        }

        private void renderHungerBar(Window window, Player player) {
            int hungerIcons = 10;
            int iconSize = 9;
            int spacing = 8;
            int startX = (window.getWidth() + 10) / 2;
            int startY = window.getHeight() - 50;

            float hungerPercentage = player.getHunger() / 20.0f;
            int fullIcons = (int) (hungerPercentage * hungerIcons);

            for (int i = 0; i < hungerIcons; i++) {
                int iconX = startX + i * spacing;

                if (i < fullIcons) {
                    glColor4f(0.5f, 0.3f, 0.0f, 1.0f);
                } else {
                    glColor4f(0.2f, 0.1f, 0.0f, 1.0f);
                }

                // Draw simple food icon (drumstick shape)
                glBegin(GL_QUADS);
                glVertex2i(iconX, startY + iconSize/3);
                glVertex2i(iconX + iconSize, startY + iconSize/3);
                glVertex2i(iconX + iconSize, startY + iconSize);
                glVertex2i(iconX, startY + iconSize);
                glEnd();

                glBegin(GL_TRIANGLES);
                glVertex2i(iconX + iconSize/2, startY);
                glVertex2i(iconX + iconSize, startY + iconSize/3);
                glVertex2i(iconX, startY + iconSize/3);
                glEnd();
            }
        }

        private void renderExperienceBar(Window window, Player player) {
            int barWidth = 182;
            int barHeight = 5;
            int startX = (window.getWidth() - barWidth) / 2;
            int startY = window.getHeight() - 35;

            // Draw bar background
            glColor4f(0.0f, 0.0f, 0.0f, 0.5f);
            glBegin(GL_QUADS);
            glVertex2i(startX, startY);
            glVertex2i(startX + barWidth, startY);
            glVertex2i(startX + barWidth, startY + barHeight);
            glVertex2i(startX, startY + barHeight);
            glEnd();

            // Draw experience fill
            float expProgress = player.getExperienceProgress();
            int fillWidth = (int) (barWidth * expProgress);

            glColor4f(0.0f, 1.0f, 0.0f, 0.8f);
            glBegin(GL_QUADS);
            glVertex2i(startX, startY);
            glVertex2i(startX + fillWidth, startY);
            glVertex2i(startX + fillWidth, startY + barHeight);
            glVertex2i(startX, startY + barHeight);
            glEnd();

            // Draw level text (simplified - would need font rendering)
            // For now, just draw a marker
            if (player.getExperienceLevel() > 0) {
                glColor4f(1.0f, 1.0f, 0.0f, 1.0f);
                int levelX = startX + barWidth / 2 - 5;
                int levelY = startY - 10;

                glBegin(GL_QUADS);
                glVertex2i(levelX, levelY);
                glVertex2i(levelX + 10, levelY);
                glVertex2i(levelX + 10, levelY + 8);
                glVertex2i(levelX, levelY + 8);
                glEnd();
            }
        }

        private void renderDebugInfo(Window window, Player player, World world) {
            glColor4f(1.0f, 1.0f, 1.0f, 0.9f);

            int x = 5;
            int y = 5;
            int lineHeight = 15;

            // Position
            String posText = String.format("XYZ: %.2f / %.2f / %.2f",
                player.getPosition().x, player.getPosition().y, player.getPosition().z);
            renderText(x, y, posText);
            y += lineHeight;

            // Rotation
            String rotText = String.format("Rotation: %.1f / %.1f",
                player.getRotation().y, player.getRotation().x);
            renderText(x, y, rotText);
            y += lineHeight;

            // Chunk position
            int chunkX = (int) Math.floor(player.getPosition().x / World.CHUNK_SIZE);
            int chunkZ = (int) Math.floor(player.getPosition().z / World.CHUNK_SIZE);
            String chunkText = String.format("Chunk: %d / %d", chunkX, chunkZ);
            renderText(x, y, chunkText);
            y += lineHeight;

            // Game mode
            String modeText = "Mode: " + player.getGameMode();
            renderText(x, y, modeText);
            y += lineHeight;

            // FPS (placeholder)
            String fpsText = "FPS: 60";
            renderText(x, y, fpsText);
        }

        private void renderText(int x, int y, String text) {
            // Simplified text rendering - would need proper font rendering
            // For now, just draw a rectangle to indicate where text would be
            int width = text.length() * 6;
            int height = 10;

            glColor4f(0.0f, 0.0f, 0.0f, 0.5f);
            glBegin(GL_QUADS);
            glVertex2i(x - 2, y - 2);
            glVertex2i(x + width + 2, y - 2);
            glVertex2i(x + width + 2, y + height + 2);
            glVertex2i(x - 2, y + height + 2);
            glEnd();

            glColor4f(1.0f, 1.0f, 1.0f, 0.9f);
        }

        public void cleanup() {
            // Cleanup HUD resources
        }
    }
}