package com.minecraft.input;

import com.minecraft.block.Block;
import com.minecraft.block.BlockType;
import com.minecraft.core.MinecraftGame;
import com.minecraft.engine.Window;
import com.minecraft.entity.Player;
import com.minecraft.world.World;
import org.joml.Vector3f;
import org.joml.Vector3i;

import static org.lwjgl.glfw.GLFW.*;

public class InputHandler {

    private final Window window;
    private final Player player;
    private final MinecraftGame game;

    // Mouse state
    private boolean firstMouse = true;
    private double lastX = 0;
    private double lastY = 0;
    private boolean mouseCaptured = true;
    private double deltaX = 0;
    private double deltaY = 0;

    // Key states
    private boolean[] previousKeys = new boolean[GLFW_KEY_LAST];
    private boolean[] previousMouseButtons = new boolean[8];

    // Settings
    private float mouseSensitivity = 0.1f;  // Reduced for smoother camera control
    private boolean invertY = false;

    // Timing for double-tap detection
    private long lastSpaceTap = 0;
    private long lastPlaceTime = 0;

    public InputHandler(Window window, Player player, MinecraftGame game) {
        this.window = window;
        this.player = player;
        this.game = game;

        // Capture mouse
        window.setCursorMode(true);
    }

    public void handleInput() {
        // Handle menu input first if any menu is visible
        if (game.getGuiManager() != null && game.getGuiManager().isMenuVisible()) {
            handleMenuInput();
            // Update previous key/mouse states and return
            for (int i = 0; i < GLFW_KEY_LAST; i++) {
                previousKeys[i] = window.isKeyPressed(i);
            }
            for (int i = 0; i < previousMouseButtons.length; i++) {
                previousMouseButtons[i] = window.isMouseButtonPressed(i);
            }
            return;
        }

        // Handle movement
        handleMovement();

        // Handle mouse look
        handleMouseLook();

        // Handle actions
        handleActions();

        // Handle hotbar selection
        handleHotbar();

        // Handle game controls
        handleGameControls();

        // Update previous key states
        for (int i = 0; i < GLFW_KEY_LAST; i++) {
            previousKeys[i] = window.isKeyPressed(i);
        }

        // Update previous mouse button states
        for (int i = 0; i < previousMouseButtons.length; i++) {
            previousMouseButtons[i] = window.isMouseButtonPressed(i);
        }
    }

    private void handleMovement() {
        float forward = 0;
        float strafe = 0;

        // WASD movement
        if (window.isKeyPressed(GLFW_KEY_W)) {
            forward = 1;
        }
        if (window.isKeyPressed(GLFW_KEY_S)) {
            forward = -1;
        }
        if (window.isKeyPressed(GLFW_KEY_A)) {
            strafe = -1;
        }
        if (window.isKeyPressed(GLFW_KEY_D)) {
            strafe = 1;
        }

        // Normalize diagonal movement
        if (forward != 0 && strafe != 0) {
            forward *= 0.707f;
            strafe *= 0.707f;
        }

        player.move(forward, strafe);

        // Sprint
        player.setSprinting(window.isKeyPressed(GLFW_KEY_LEFT_CONTROL) && forward > 0);

        // Sneak
        player.setSneaking(window.isKeyPressed(GLFW_KEY_LEFT_SHIFT));

        // Jump
        if (window.isKeyPressed(GLFW_KEY_SPACE)) {
            player.jump();
        }

        // Descend (when flying or sneaking)
        if (window.isKeyPressed(GLFW_KEY_LEFT_SHIFT)) {
            player.descend();
        }

        // Toggle flying (creative mode, double-tap space)
        if (player.getGameMode() == Player.GameMode.CREATIVE) {
            if (wasKeyJustPressed(GLFW_KEY_SPACE)) {
                // Simple double-tap detection
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastSpaceTap < 300) {
                    player.setFlying(!player.isFlying());
                }
                lastSpaceTap = currentTime;
            }
        }
    }

    private void handleMouseLook() {
        if (!mouseCaptured) {
            firstMouse = true;
            return;
        }

        // Get the current mouse delta from the window
        deltaX = window.getMouseDeltaX();
        deltaY = window.getMouseDeltaY();

        // Skip first frame after capture to avoid jump
        if (firstMouse) {
            firstMouse = false;
            return;
        }

        // Apply dead zone to prevent drift from small trackpad movements
        double deadZone = 0.05;
        if (Math.abs(deltaX) < deadZone) deltaX = 0;
        if (Math.abs(deltaY) < deadZone) deltaY = 0;

        // Apply sensitivity (reduced and inverted X for correct trackpad behavior)
        double xOffset = -deltaX * mouseSensitivity;  // Inverted for correct horizontal movement
        double yOffset = deltaY * mouseSensitivity;

        if (invertY) {
            yOffset = -yOffset;
        }

        // Update rotation
        Vector3f rotation = player.getRotation();
        rotation.y += (float) xOffset;
        rotation.x -= (float) yOffset; // Negative because moving mouse up should look up

        // Clamp pitch
        rotation.x = Math.max(-90, Math.min(90, rotation.x));

        // Normalize yaw
        while (rotation.y >= 360) {
            rotation.y -= 360;
        }
        while (rotation.y < 0) {
            rotation.y += 360;
        }

        player.setRotation(rotation);
    }

    private void handleActions() {
        World world = game.getWorld();

        // Left click - break block (and trigger hand animation)
        if (window.isMouseButtonPressed(GLFW_MOUSE_BUTTON_LEFT)) {
            // Trigger hand swing animation in renderer
            if (game.getRenderer() != null && game.getRenderer().getHandRenderer() != null) {
                game.getRenderer().getHandRenderer().startSwing();
            }

            Vector3i targetBlock = player.getLookingAt(world);
            if (targetBlock != null) {
                if (player.getMiningBlock() == null ||
                    !player.getMiningBlock().equals(targetBlock)) {
                    player.startMining(world, targetBlock.x, targetBlock.y, targetBlock.z);
                }
            } else {
                player.stopMining();
            }
        } else {
            player.stopMining();
        }

        // Right click - place block (detect on press, not hold)
        if (wasMouseButtonJustPressed(GLFW_MOUSE_BUTTON_RIGHT)) {
            Vector3i targetBlock = player.getLookingAt(world);
            if (targetBlock != null) {
                Vector3i placePos = player.getPlacementPosition(world, targetBlock);
                if (placePos != null) {
                    // Get selected block from hotbar
                    BlockType selectedBlock = getSelectedBlock();
                    if (selectedBlock != null && selectedBlock != BlockType.AIR) {
                        player.placeBlock(world, placePos.x, placePos.y, placePos.z, selectedBlock);
                    }
                }
            }
        }

        // Middle click - pick block
        if (window.isMouseButtonPressed(GLFW_MOUSE_BUTTON_MIDDLE)) {
            if (player.getGameMode() == Player.GameMode.CREATIVE) {
                Vector3i targetBlock = player.getLookingAt(world);
                if (targetBlock != null) {
                    Block block = world.getBlock(targetBlock.x, targetBlock.y, targetBlock.z);
                    if (block != null && block.getType() != BlockType.AIR) {
                        // TODO: Add block to hotbar
                    }
                }
            }
        }
    }

    private void handleHotbar() {
        // Number keys for hotbar selection
        for (int i = 0; i < 9; i++) {
            if (window.isKeyPressed(GLFW_KEY_1 + i)) {
                player.setSelectedHotbarSlot(i);
            }
        }

        // Scroll wheel for hotbar
        double scrollY = window.getScrollY();
        if (scrollY != 0) {
            int currentSlot = player.getSelectedHotbarSlot();
            if (scrollY > 0) {
                currentSlot--;
            } else {
                currentSlot++;
            }

            // Wrap around
            if (currentSlot < 0) currentSlot = 8;
            if (currentSlot > 8) currentSlot = 0;

            player.setSelectedHotbarSlot(currentSlot);
        }
    }

    private void handleGameControls() {
        // Escape - pause/menu
        if (wasKeyJustPressed(GLFW_KEY_ESCAPE)) {
            if (mouseCaptured) {
                mouseCaptured = false;
                window.setCursorMode(false);
                game.setGameState(MinecraftGame.GameState.PAUSED);
                // Show the pause menu
                if (game.getGuiManager() != null) {
                    game.getGuiManager().showPauseMenu();
                }
            } else {
                mouseCaptured = true;
                window.setCursorMode(true);
                firstMouse = true;
                game.setGameState(MinecraftGame.GameState.IN_GAME);
                // Hide the pause menu
                if (game.getGuiManager() != null) {
                    game.getGuiManager().hidePauseMenu();
                }
            }
        }

        // E - Inventory
        if (wasKeyJustPressed(GLFW_KEY_E)) {
            if (game.getGameState() == MinecraftGame.GameState.IN_GAME) {
                game.setGameState(MinecraftGame.GameState.INVENTORY);
                mouseCaptured = false;
                window.setCursorMode(false);
            } else if (game.getGameState() == MinecraftGame.GameState.INVENTORY) {
                game.setGameState(MinecraftGame.GameState.IN_GAME);
                mouseCaptured = true;
                window.setCursorMode(true);
                firstMouse = true;
            }
        }

        // F3 - Debug info
        if (wasKeyJustPressed(GLFW_KEY_F3)) {
            // TODO: Toggle debug info display
        }

        // F5 - Change camera perspective
        if (wasKeyJustPressed(GLFW_KEY_F5)) {
            game.getRenderer().getCamera().cycleMode();
        }

        // Game mode switching (debug)
        if (wasKeyJustPressed(GLFW_KEY_F1)) {
            player.setGameMode(Player.GameMode.SURVIVAL);
        }
        if (wasKeyJustPressed(GLFW_KEY_F2)) {
            player.setGameMode(Player.GameMode.CREATIVE);
        }
        if (wasKeyJustPressed(GLFW_KEY_F3) && window.isKeyPressed(GLFW_KEY_LEFT_SHIFT)) {
            player.setGameMode(Player.GameMode.SPECTATOR);
        }

        // Q - Drop item
        if (wasKeyJustPressed(GLFW_KEY_Q)) {
            // TODO: Drop selected item
        }
    }

    private boolean wasKeyJustPressed(int key) {
        return window.isKeyPressed(key) && !previousKeys[key];
    }

    private boolean wasMouseButtonJustPressed(int button) {
        return window.isMouseButtonPressed(button) && !previousMouseButtons[button];
    }

    private BlockType getSelectedBlock() {
        // TODO: Get from inventory based on selected hotbar slot
        // For now, return a default block
        int slot = player.getSelectedHotbarSlot();
        switch (slot) {
            case 0: return BlockType.STONE;
            case 1: return BlockType.DIRT;
            case 2: return BlockType.GRASS;
            case 3: return BlockType.COBBLESTONE;
            case 4: return BlockType.WOOD_PLANKS;
            case 5: return BlockType.WOOD_LOG;
            case 6: return BlockType.GLASS;
            case 7: return BlockType.TORCH;
            case 8: return BlockType.TNT;
            default: return BlockType.STONE;
        }
    }

    public float getMouseSensitivity() {
        return mouseSensitivity;
    }

    public void setMouseSensitivity(float sensitivity) {
        this.mouseSensitivity = sensitivity;
    }

    public boolean isInvertY() {
        return invertY;
    }

    public void setInvertY(boolean invertY) {
        this.invertY = invertY;
    }

    public boolean isMouseCaptured() {
        return mouseCaptured;
    }

    public void setMouseCaptured(boolean captured) {
        this.mouseCaptured = captured;
        if (captured) {
            firstMouse = true;
        }
    }

    private void handleMenuInput() {
        // Get mouse position
        double[] mouseX = new double[1];
        double[] mouseY = new double[1];
        glfwGetCursorPos(window.getHandle(), mouseX, mouseY);

        // Update hover states for all visible menus
        if (game.getGuiManager().getMainMenu() != null && game.getGuiManager().getMainMenu().isVisible()) {
            game.getGuiManager().getMainMenu().updateMouseHover((float)mouseX[0], (float)mouseY[0], window);
        }
        if (game.getGuiManager().getPauseMenu() != null && game.getGuiManager().getPauseMenu().isVisible()) {
            game.getGuiManager().getPauseMenu().updateMouseHover((float)mouseX[0], (float)mouseY[0], window);
        }
        if (game.getGuiManager().getOptionsMenu() != null && game.getGuiManager().getOptionsMenu().isVisible()) {
            game.getGuiManager().getOptionsMenu().updateMouseHover((float)mouseX[0], (float)mouseY[0], window);
        }

        // Handle mouse click
        if (wasMouseButtonJustPressed(GLFW_MOUSE_BUTTON_LEFT)) {
            // Handle main menu clicks
            if (game.getGuiManager().getMainMenu() != null && game.getGuiManager().getMainMenu().isVisible()) {
                int result = game.getGuiManager().getMainMenu().handleClick((float)mouseX[0], (float)mouseY[0], window);
                switch(result) {
                    case 1: // Singleplayer
                        game.getGuiManager().hideMainMenu();
                        game.setGameState(MinecraftGame.GameState.IN_GAME);
                        mouseCaptured = true;
                        window.setCursorMode(true);
                        firstMouse = true;
                        break;
                    case 3: // Options
                        game.getGuiManager().hideMainMenu();
                        game.getGuiManager().showOptionsMenu();
                        break;
                    case 4: // Quit
                        window.setShouldClose(true);
                        break;
                }
            }
            // Handle pause menu clicks
            else if (game.getGuiManager().getPauseMenu() != null && game.getGuiManager().getPauseMenu().isVisible()) {
                int result = game.getGuiManager().getPauseMenu().handleClick((float)mouseX[0], (float)mouseY[0], window);
                switch(result) {
                    case 1: // Resume
                        game.getGuiManager().hidePauseMenu();
                        game.setGameState(MinecraftGame.GameState.IN_GAME);
                        mouseCaptured = true;
                        window.setCursorMode(true);
                        firstMouse = true;
                        break;
                    case 2: // Options
                        game.getGuiManager().hidePauseMenu();
                        game.getGuiManager().showOptionsMenu();
                        break;
                    case 3: // Save and Quit to Title - properly close world
                        game.getGuiManager().hidePauseMenu();
                        game.returnToMainMenu(); // Properly cleanup world and return to main menu
                        mouseCaptured = false;
                        window.setCursorMode(false);
                        break;
                }
            }
            // Handle options menu clicks
            else if (game.getGuiManager().getOptionsMenu() != null && game.getGuiManager().getOptionsMenu().isVisible()) {
                int result = game.getGuiManager().getOptionsMenu().handleClick((float)mouseX[0], (float)mouseY[0], window);
                if (result == 1) { // Done
                    game.getGuiManager().hideOptionsMenu();
                    // Go back to previous menu
                    if (game.getGameState() == MinecraftGame.GameState.IN_GAME ||
                        game.getGameState() == MinecraftGame.GameState.PAUSED) {
                        game.getGuiManager().showPauseMenu();
                    } else {
                        game.getGuiManager().showMainMenu();
                    }
                }
            }
        }

        // Handle escape key for menus
        if (wasKeyJustPressed(GLFW_KEY_ESCAPE)) {
            if (game.getGuiManager().getOptionsMenu() != null && game.getGuiManager().getOptionsMenu().isVisible()) {
                game.getGuiManager().hideOptionsMenu();
                // Go back to previous menu
                if (game.getGameState() == MinecraftGame.GameState.PAUSED) {
                    game.getGuiManager().showPauseMenu();
                } else {
                    game.getGuiManager().showMainMenu();
                }
            }
        }
    }
}