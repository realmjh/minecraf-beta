package com.minecraft.block;

import org.joml.Vector3f;
import org.joml.Vector3i;

public class Block {

    private final BlockType type;
    private final Vector3i position;
    private byte lightLevel;
    private byte skyLight;

    public Block(BlockType type, int x, int y, int z) {
        this.type = type;
        this.position = new Vector3i(x, y, z);
        this.lightLevel = 0;
        this.skyLight = 15; // Max sky light by default
    }

    public BlockType getType() {
        return type;
    }

    public Vector3i getPosition() {
        return position;
    }

    public int getX() {
        return position.x;
    }

    public int getY() {
        return position.y;
    }

    public int getZ() {
        return position.z;
    }

    public boolean isOpaque() {
        return type.isOpaque();
    }

    public boolean isSolid() {
        return type.isSolid();
    }

    public byte getLightLevel() {
        return lightLevel;
    }

    public void setLightLevel(byte lightLevel) {
        this.lightLevel = lightLevel;
    }

    public byte getSkyLight() {
        return skyLight;
    }

    public void setSkyLight(byte skyLight) {
        this.skyLight = skyLight;
    }

    public float getHardness() {
        return type.getHardness();
    }

    public ItemDrop[] getDrops() {
        return type.getDrops();
    }

    public static class ItemDrop {
        public final int itemId;
        public final int count;
        public final float chance;

        public ItemDrop(int itemId, int count, float chance) {
            this.itemId = itemId;
            this.count = count;
            this.chance = chance;
        }
    }
}