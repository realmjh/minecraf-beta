package com.minecraft.entity;

import com.minecraft.world.World;
import org.joml.Vector3f;

public abstract class Entity {

    protected Vector3f position;
    protected Vector3f velocity;
    protected Vector3f rotation;
    protected float width;
    protected float height;
    protected boolean onGround;
    protected boolean noClip;
    protected float health;
    protected float maxHealth;

    public Entity(float x, float y, float z) {
        this.position = new Vector3f(x, y, z);
        this.velocity = new Vector3f();
        this.rotation = new Vector3f();
        this.width = 0.6f;
        this.height = 1.8f;
        this.onGround = false;
        this.noClip = false;
        this.health = 20.0f;
        this.maxHealth = 20.0f;
    }

    public abstract void update(float deltaTime, World world);

    protected void applyGravity(float deltaTime) {
        if (!onGround && !noClip) {
            velocity.y -= 32.0f * deltaTime; // Gravity acceleration
            velocity.y = Math.max(velocity.y, -50.0f); // Terminal velocity
        }
    }

    protected void applyFriction(float deltaTime) {
        if (onGround) {
            velocity.x *= Math.pow(0.1, deltaTime);
            velocity.z *= Math.pow(0.1, deltaTime);
        } else {
            // Air resistance
            velocity.x *= Math.pow(0.5, deltaTime);
            velocity.z *= Math.pow(0.5, deltaTime);
        }
    }

    protected void updatePosition(float deltaTime, World world) {
        if (noClip) {
            position.add(velocity.x * deltaTime, velocity.y * deltaTime, velocity.z * deltaTime);
            return;
        }

        // Store old position
        float oldX = position.x;
        float oldY = position.y;
        float oldZ = position.z;

        // Calculate new position
        float newX = position.x + velocity.x * deltaTime;
        float newY = position.y + velocity.y * deltaTime;
        float newZ = position.z + velocity.z * deltaTime;

        // Check collisions for each axis separately
        if (canMoveTo(world, newX, oldY, oldZ)) {
            position.x = newX;
        } else {
            velocity.x = 0;
        }

        if (canMoveTo(world, position.x, newY, oldZ)) {
            position.y = newY;
            onGround = false;
        } else {
            if (velocity.y < 0) {
                onGround = true;
            }
            velocity.y = 0;
        }

        if (canMoveTo(world, position.x, position.y, newZ)) {
            position.z = newZ;
        } else {
            velocity.z = 0;
        }
    }

    protected boolean canMoveTo(World world, float x, float y, float z) {
        // Check bounding box corners
        float hw = width / 2;

        // Check all corners of the bounding box
        return !world.isBlockSolid((int) Math.floor(x - hw), (int) Math.floor(y), (int) Math.floor(z - hw)) &&
               !world.isBlockSolid((int) Math.floor(x + hw), (int) Math.floor(y), (int) Math.floor(z - hw)) &&
               !world.isBlockSolid((int) Math.floor(x - hw), (int) Math.floor(y), (int) Math.floor(z + hw)) &&
               !world.isBlockSolid((int) Math.floor(x + hw), (int) Math.floor(y), (int) Math.floor(z + hw)) &&
               !world.isBlockSolid((int) Math.floor(x - hw), (int) Math.floor(y + height), (int) Math.floor(z - hw)) &&
               !world.isBlockSolid((int) Math.floor(x + hw), (int) Math.floor(y + height), (int) Math.floor(z - hw)) &&
               !world.isBlockSolid((int) Math.floor(x - hw), (int) Math.floor(y + height), (int) Math.floor(z + hw)) &&
               !world.isBlockSolid((int) Math.floor(x + hw), (int) Math.floor(y + height), (int) Math.floor(z + hw)) &&
               !world.isBlockSolid((int) Math.floor(x), (int) Math.floor(y + height * 0.5f), (int) Math.floor(z));
    }

    public void takeDamage(float damage) {
        health -= damage;
        if (health <= 0) {
            health = 0;
            onDeath();
        }
    }

    public void heal(float amount) {
        health = Math.min(health + amount, maxHealth);
    }

    protected void onDeath() {
        // Override in subclasses
    }

    // Getters and setters
    public Vector3f getPosition() {
        return position;
    }

    public void setPosition(Vector3f position) {
        this.position = position;
    }

    public Vector3f getVelocity() {
        return velocity;
    }

    public void setVelocity(Vector3f velocity) {
        this.velocity = velocity;
    }

    public Vector3f getRotation() {
        return rotation;
    }

    public void setRotation(Vector3f rotation) {
        this.rotation = rotation;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public boolean isOnGround() {
        return onGround;
    }

    public void setOnGround(boolean onGround) {
        this.onGround = onGround;
    }

    public boolean isNoClip() {
        return noClip;
    }

    public void setNoClip(boolean noClip) {
        this.noClip = noClip;
    }

    public float getHealth() {
        return health;
    }

    public float getMaxHealth() {
        return maxHealth;
    }
}