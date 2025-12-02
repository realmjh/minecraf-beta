package com.minecraft.core;

import com.minecraft.engine.GameEngine;
import com.minecraft.engine.IGameLogic;
import com.minecraft.engine.Window;
import com.minecraft.engine.Timer;
import com.minecraft.render.Renderer;
import com.minecraft.world.World;
import com.minecraft.entity.Player;
import com.minecraft.input.InputHandler;
import com.minecraft.gui.GuiManager;
import com.minecraft.audio.AudioManager;
import org.joml.Vector3f;

public class MinecraftGame implements IGameLogic {

    private static final String TITLE = "Minecraft Beta Clone";
    private static final int TARGET_FPS = 60;
    private static final int TARGET_UPS = 20; // Minecraft runs at 20 ticks per second

    private Renderer renderer;
    private World world;
    private Player player;
    private InputHandler inputHandler;
    private GuiManager guiManager;
    private AudioManager audioManager;
    private GameState gameState;

    private boolean isRunning = true;

    public enum GameState {
        MAIN_MENU,
        IN_GAME,
        PAUSED,
        INVENTORY,
        CRAFTING
    }

    public static void main(String[] args) {
        try {
            MinecraftGame game = new MinecraftGame();
            GameEngine engine = new GameEngine(TITLE, 1280, 720, TARGET_FPS, TARGET_UPS, game);
            engine.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void init(Window window) throws Exception {
        // Initialize renderer
        renderer = new Renderer(window);
        renderer.init();

        // Initialize world
        world = new World(System.currentTimeMillis());
        world.init();

        // Initialize player
        Vector3f spawnPos = world.getSpawnPosition();
        player = new Player(spawnPos.x, spawnPos.y, spawnPos.z);

        // Initialize input handler
        inputHandler = new InputHandler(window, player, this);

        // Initialize GUI manager
        guiManager = new GuiManager(window);
        guiManager.init();

        // Connect renderer to GUI manager for settings
        guiManager.setRenderer(renderer);

        // Apply settings to renderer and window
        renderer.setFov(guiManager.getGameSettings().getFov());
        renderer.setRenderDistance(guiManager.getGameSettings().getRenderDistance());
        window.setVSync(guiManager.getGameSettings().isVsyncEnabled());

        // Initialize audio
        audioManager = new AudioManager();
        audioManager.init();

        // Set initial game state to show main menu
        gameState = GameState.MAIN_MENU;
        guiManager.showMainMenu();

        // Release mouse for menu navigation
        window.setCursorMode(false);
        inputHandler.setMouseCaptured(false);

        System.out.println("Minecraft Beta Clone initialized successfully!");
    }

    @Override
    public void input(Window window) {
        inputHandler.handleInput();
    }

    @Override
    public void update(float interval) {
        if (gameState == GameState.IN_GAME) {
            // Update player
            player.update(interval, world);

            // Update world (block updates, entities, etc.)
            world.update(interval, player);

            // Update GUI
            guiManager.update(interval, player, world);

            // Update audio listener position
            audioManager.updateListenerPosition(player.getPosition(), player.getRotation());
        }
    }

    @Override
    public void render(Window window) {
        if (window.isResized()) {
            renderer.onWindowResize(window);
        }

        renderer.render(window, world, player, guiManager);
    }

    @Override
    public void cleanup() {
        renderer.cleanup();
        world.cleanup();
        audioManager.cleanup();
        guiManager.cleanup();
    }

    public void setGameState(GameState state) {
        this.gameState = state;
    }

    public GameState getGameState() {
        return gameState;
    }

    public World getWorld() {
        return world;
    }

    public Player getPlayer() {
        return player;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public AudioManager getAudioManager() {
        return audioManager;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void stop() {
        isRunning = false;
    }

    public Renderer getRenderer() {
        return renderer;
    }

    /**
     * Properly saves and closes the current world, then returns to the main menu
     * This is called when the player clicks "Save and Quit to Title"
     */
    public void returnToMainMenu() {
        // Save the world (in future implementation with world saving)
        // For now, just cleanup the world properly

        if (world != null) {
            System.out.println("Closing world...");
            world.cleanup();
        }

        // Re-initialize a fresh world for next time player starts game
        world = new World(System.currentTimeMillis());
        world.init();

        // Reset player to spawn position
        Vector3f spawnPos = world.getSpawnPosition();
        player = new Player(spawnPos.x, spawnPos.y, spawnPos.z);

        // Show main menu
        gameState = GameState.MAIN_MENU;
        guiManager.showMainMenu();

        System.out.println("Returned to main menu");
    }
}