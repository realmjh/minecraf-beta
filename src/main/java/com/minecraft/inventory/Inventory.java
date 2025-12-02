package com.minecraft.inventory;

import com.minecraft.block.BlockType;

public class Inventory {

    private ItemStack[] items;
    private int size;

    public Inventory(int size) {
        this.size = size;
        this.items = new ItemStack[size];
    }

    public boolean addItem(int itemId, int count) {
        // First, try to add to existing stacks
        for (int i = 0; i < size; i++) {
            if (items[i] != null && items[i].getItemId() == itemId) {
                int maxStack = getMaxStackSize(itemId);
                int canAdd = Math.min(count, maxStack - items[i].getCount());
                if (canAdd > 0) {
                    items[i].setCount(items[i].getCount() + canAdd);
                    count -= canAdd;
                    if (count <= 0) return true;
                }
            }
        }

        // Then, add to empty slots
        for (int i = 0; i < size; i++) {
            if (items[i] == null) {
                int maxStack = getMaxStackSize(itemId);
                int toAdd = Math.min(count, maxStack);
                items[i] = new ItemStack(itemId, toAdd);
                count -= toAdd;
                if (count <= 0) return true;
            }
        }

        return count <= 0;
    }

    public boolean removeItem(int itemId, int count) {
        int remaining = count;

        for (int i = 0; i < size; i++) {
            if (items[i] != null && items[i].getItemId() == itemId) {
                int toRemove = Math.min(remaining, items[i].getCount());
                items[i].setCount(items[i].getCount() - toRemove);
                remaining -= toRemove;

                if (items[i].getCount() <= 0) {
                    items[i] = null;
                }

                if (remaining <= 0) return true;
            }
        }

        return remaining <= 0;
    }

    public boolean hasItem(int itemId, int count) {
        int total = 0;
        for (int i = 0; i < size; i++) {
            if (items[i] != null && items[i].getItemId() == itemId) {
                total += items[i].getCount();
                if (total >= count) return true;
            }
        }
        return false;
    }

    public ItemStack getItem(int slot) {
        if (slot >= 0 && slot < size) {
            return items[slot];
        }
        return null;
    }

    public void setItem(int slot, ItemStack item) {
        if (slot >= 0 && slot < size) {
            items[slot] = item;
        }
    }

    public void clear() {
        for (int i = 0; i < size; i++) {
            items[i] = null;
        }
    }

    public int getSize() {
        return size;
    }

    public int getEmptySlots() {
        int empty = 0;
        for (int i = 0; i < size; i++) {
            if (items[i] == null) empty++;
        }
        return empty;
    }

    public int getUsedSlots() {
        return size - getEmptySlots();
    }

    private int getMaxStackSize(int itemId) {
        // Get max stack size from block type
        BlockType blockType = BlockType.getById(itemId);
        if (blockType != null) {
            return blockType.getMaxStackSize();
        }
        // Default stack size for items
        return 64;
    }

    public static class ItemStack {
        private final int itemId;
        private int count;
        private int damage;
        private String customName;

        public ItemStack(int itemId, int count) {
            this.itemId = itemId;
            this.count = count;
            this.damage = 0;
        }

        public ItemStack(int itemId, int count, int damage) {
            this.itemId = itemId;
            this.count = count;
            this.damage = damage;
        }

        public int getItemId() {
            return itemId;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }

        public int getDamage() {
            return damage;
        }

        public void setDamage(int damage) {
            this.damage = damage;
        }

        public String getCustomName() {
            return customName;
        }

        public void setCustomName(String customName) {
            this.customName = customName;
        }

        public ItemStack copy() {
            ItemStack copy = new ItemStack(itemId, count, damage);
            copy.customName = customName;
            return copy;
        }
    }
}