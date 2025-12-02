package com.minecraft.entity;

import com.minecraft.block.Block;
import com.minecraft.block.BlockType;
import com.minecraft.inventory.Inventory;
import com.minecraft.world.World;
import org.joml.Vector3f;
import org.joml.Vector3i;

public class Player extends Entity {

    // Movement constants
    private static final float WALK_SPEED = 4.3f;
    private static final float SPRINT_SPEED = 6.0f;
    private static final float SNEAK_SPEED = 1.3f;
    private static final float JUMP_VELOCITY = 9.0f;
    private static final float FLY_SPEED = 10.0f;

    // Player state
    private boolean sprinting;
    private boolean sneaking;
    private boolean flying;
    private GameMode gameMode;

    // Player capabilities
    private float reach = 5.0f;
    private float miningSpeed = 1.0f;
    private float miningProgress = 0.0f;
    private Vector3i miningBlock = null;

    // Inventory
    private Inventory inventory;
    private int selectedHotbarSlot = 0;

    // Food and saturation
    private float hunger = 20.0f;
    private float saturation = 5.0f;

    // Experience
    private int experienceLevel = 0;
    private float experienceProgress = 0.0f;

    public enum GameMode {
        SURVIVAL,
        CREATIVE,
        ADVENTURE,
        SPECTATOR
    }

    public Player(float x, float y, float z) {
        super(x, y, z);
        this.width = 0.6f;
        this.height = 1.8f;
        this.gameMode = GameMode.SURVIVAL;
        this.inventory = new Inventory(36); // 9 hotbar + 27 main inventory
    }

    @Override
    public void update(float deltaTime, World world) {
        // Apply physics
        if (gameMode != GameMode.CREATIVE && gameMode != GameMode.SPECTATOR) {
            applyGravity(deltaTime);
        }

        // Update position
        updatePosition(deltaTime, world);

        // Apply friction
        if (!flying) {
            applyFriction(deltaTime);
        }

        // Update hunger
        if (gameMode == GameMode.SURVIVAL) {
            updateHunger(deltaTime);
        }

        // Update mining
        if (miningBlock != null) {
            updateMining(deltaTime, world);
        }

        // Regenerate health if hunger is high
        if (hunger >= 18 && health < maxHealth) {
            heal(deltaTime * 0.5f);
        }
    }

    private void updateHunger(float deltaTime) {
        // Decrease hunger over time
        if (sprinting) {
            hunger -= deltaTime * 0.1f;
        } else {
            hunger -= deltaTime * 0.01f;
        }

        hunger = Math.max(0, hunger);

        // Take damage if starving
        if (hunger <= 0) {
            takeDamage(deltaTime * 0.5f);
        }
    }

    private void updateMining(float deltaTime, World world) {
        Block block = world.getBlock(miningBlock.x, miningBlock.y, miningBlock.z);
        if (block == null || block.getType() == BlockType.AIR) {
            stopMining();
            return;
        }

        float hardness = block.getHardness();
        if (hardness < 0) {
            // Unbreakable
            stopMining();
            return;
        }

        // Calculate mining speed based on tool and block
        float speed = getMiningSpeed(block.getType());
        miningProgress += deltaTime * speed / hardness;

        if (miningProgress >= 1.0f) {
            // Break the block
            breakBlock(world, miningBlock.x, miningBlock.y, miningBlock.z);
            stopMining();
        }
    }

    private float getMiningSpeed(BlockType blockType) {
        // TODO: Check tool effectiveness
        float baseSpeed = 1.0f;

        // Apply mining speed multiplier
        baseSpeed *= miningSpeed;

        // Apply mining fatigue or haste effects
        if (isUnderwater()) {
            baseSpeed *= 0.2f;
        }

        if (!onGround) {
            baseSpeed *= 0.2f;
        }

        return baseSpeed;
    }

    private boolean isUnderwater() {
        World world = null; // TODO: Get world reference
        if (world != null) {
            Block headBlock = world.getBlock(
                (int) Math.floor(position.x),
                (int) Math.floor(position.y + height - 0.1f),
                (int) Math.floor(position.z)
            );
            return headBlock != null &&
                   (headBlock.getType() == BlockType.WATER ||
                    headBlock.getType() == BlockType.WATER_STATIONARY);
        }
        return false;
    }

    public void move(float forward, float strafe) {
        float speed = WALK_SPEED;

        if (sprinting && !sneaking) {
            speed = SPRINT_SPEED;
        } else if (sneaking) {
            speed = SNEAK_SPEED;
        }

        if (flying) {
            speed = FLY_SPEED;
        }

        // Calculate movement direction based on rotation
        float yaw = (float) Math.toRadians(rotation.y);

        float dx = (float) (forward * Math.sin(yaw) + strafe * Math.cos(yaw));
        float dz = (float) (forward * -Math.cos(yaw) + strafe * Math.sin(yaw));

        velocity.x = dx * speed;
        velocity.z = dz * speed;
    }

    public void jump() {
        if (onGround && !flying) {
            velocity.y = JUMP_VELOCITY;
            onGround = false;

            // Consume more hunger when jumping
            if (gameMode == GameMode.SURVIVAL) {
                hunger -= 0.05f;
            }
        } else if (flying) {
            velocity.y = FLY_SPEED;
        }
    }

    public void descend() {
        if (flying) {
            velocity.y = -FLY_SPEED;
        } else if (sneaking) {
            // Prevent falling off edges
            // TODO: Implement edge detection
        }
    }

    public void startMining(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block != null && block.getType() != BlockType.AIR) {
            miningBlock = new Vector3i(x, y, z);
            miningProgress = 0.0f;

            // Instant break in creative
            if (gameMode == GameMode.CREATIVE) {
                breakBlock(world, x, y, z);
                stopMining();
            }
        }
    }

    public void stopMining() {
        miningBlock = null;
        miningProgress = 0.0f;
    }

    private void breakBlock(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block != null) {
            // Drop items in survival
            if (gameMode == GameMode.SURVIVAL) {
                Block.ItemDrop[] drops = block.getDrops();
                for (Block.ItemDrop drop : drops) {
                    if (Math.random() <= drop.chance) {
                        // TODO: Spawn item entity
                        // For now, add directly to inventory
                        inventory.addItem(drop.itemId, drop.count);
                    }
                }
            }

            // Remove the block
            world.setBlock(x, y, z, BlockType.AIR);
        }
    }

    public void placeBlock(World world, int x, int y, int z, BlockType type) {
        // Check if position is valid and empty
        Block existing = world.getBlock(x, y, z);
        if (existing == null || existing.getType() == BlockType.AIR) {
            // Check if player has the block in inventory (survival mode)
            if (gameMode == GameMode.SURVIVAL) {
                if (!inventory.removeItem(type.getId(), 1)) {
                    return; // No block to place
                }
            }

            world.setBlock(x, y, z, type);
        }
    }

    private Vector3i lastLookingAt = null;
    private BlockType.BlockFace lastLookingAtFace = null;

    public Vector3i getLookingAt(World world) {
        float reach = this.reach;
        float step = 0.01f;  // Very small step for accurate detection

        // Calculate view direction from camera rotation
        float yawRad = (float) Math.toRadians(rotation.y);
        float pitchRad = (float) Math.toRadians(rotation.x);

        Vector3f direction = new Vector3f(
            (float) (Math.sin(yawRad) * Math.cos(pitchRad)),
            (float) -Math.sin(pitchRad),
            (float) (-Math.cos(yawRad) * Math.cos(pitchRad))
        );
        direction.normalize();

        Vector3i previousBlock = null;

        // Start from eye position
        Vector3f eyePos = new Vector3f(position.x, position.y + height * 0.85f, position.z);

        for (float distance = 0; distance < reach; distance += step) {
            Vector3f checkPos = new Vector3f(
                eyePos.x + direction.x * distance,
                eyePos.y + direction.y * distance,
                eyePos.z + direction.z * distance
            );

            int blockX = (int) Math.floor(checkPos.x);
            int blockY = (int) Math.floor(checkPos.y);
            int blockZ = (int) Math.floor(checkPos.z);

            Block block = world.getBlock(blockX, blockY, blockZ);
            if (block != null && block.getType() != BlockType.AIR) {
                lastLookingAt = new Vector3i(blockX, blockY, blockZ);

                // Determine which face we hit
                if (previousBlock != null) {
                    int dx = blockX - previousBlock.x;
                    int dy = blockY - previousBlock.y;
                    int dz = blockZ - previousBlock.z;

                    if (dx != 0) lastLookingAtFace = dx > 0 ? BlockType.BlockFace.WEST : BlockType.BlockFace.EAST;
                    else if (dy != 0) lastLookingAtFace = dy > 0 ? BlockType.BlockFace.BOTTOM : BlockType.BlockFace.TOP;
                    else if (dz != 0) lastLookingAtFace = dz > 0 ? BlockType.BlockFace.NORTH : BlockType.BlockFace.SOUTH;
                }

                return new Vector3i(blockX, blockY, blockZ);
            }

            previousBlock = new Vector3i(blockX, blockY, blockZ);
        }

        lastLookingAt = null;
        lastLookingAtFace = null;
        return null;
    }

    public Vector3i getPlacementPosition(World world, Vector3i targetBlock) {
        if (targetBlock == null || lastLookingAtFace == null) return null;

        // Simply place on the face we're looking at
        int placeX = targetBlock.x + lastLookingAtFace.offsetX;
        int placeY = targetBlock.y + lastLookingAtFace.offsetY;
        int placeZ = targetBlock.z + lastLookingAtFace.offsetZ;

        // Check if the position is empty
        Block existing = world.getBlock(placeX, placeY, placeZ);
        if (existing == null || existing.getType() == BlockType.AIR) {
            return new Vector3i(placeX, placeY, placeZ);
        }

        return null;
    }

    @Override
    protected void onDeath() {
        // Respawn at spawn point
        Vector3f spawn = new Vector3f(0, 100, 0); // TODO: Get actual spawn point
        position.set(spawn);
        health = maxHealth;
        hunger = 20.0f;

        // Drop items on death
        if (gameMode == GameMode.SURVIVAL) {
            // TODO: Drop inventory items
            inventory.clear();
        }
    }

    // Getters and setters
    public boolean isSprinting() {
        return sprinting;
    }

    public void setSprinting(boolean sprinting) {
        this.sprinting = sprinting;
    }

    public boolean isSneaking() {
        return sneaking;
    }

    public void setSneaking(boolean sneaking) {
        this.sneaking = sneaking;
    }

    public boolean isFlying() {
        return flying;
    }

    public void setFlying(boolean flying) {
        this.flying = flying;
        if (flying) {
            onGround = false;
        }
    }

    public GameMode getGameMode() {
        return gameMode;
    }

    public void setGameMode(GameMode gameMode) {
        this.gameMode = gameMode;

        // Update capabilities based on game mode
        if (gameMode == GameMode.CREATIVE) {
            flying = true;
            noClip = false;
        } else if (gameMode == GameMode.SPECTATOR) {
            flying = true;
            noClip = true;
        } else {
            flying = false;
            noClip = false;
        }
    }

    public Inventory getInventory() {
        return inventory;
    }

    public int getSelectedHotbarSlot() {
        return selectedHotbarSlot;
    }

    public void setSelectedHotbarSlot(int slot) {
        this.selectedHotbarSlot = Math.max(0, Math.min(8, slot));
    }

    public float getHunger() {
        return hunger;
    }

    public void setHunger(float hunger) {
        this.hunger = Math.max(0, Math.min(20, hunger));
    }

    public float getSaturation() {
        return saturation;
    }

    public void setSaturation(float saturation) {
        this.saturation = Math.max(0, Math.min(20, saturation));
    }

    public int getExperienceLevel() {
        return experienceLevel;
    }

    public float getExperienceProgress() {
        return experienceProgress;
    }

    public void addExperience(int amount) {
        // TODO: Implement experience calculation
    }

    public float getMiningProgress() {
        return miningProgress;
    }

    public Vector3i getMiningBlock() {
        return miningBlock;
    }

    public boolean isMoving() {
        return Math.abs(velocity.x) > 0.01f || Math.abs(velocity.z) > 0.01f;
    }
}