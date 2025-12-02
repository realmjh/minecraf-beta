package com.minecraft.block;

public enum BlockType {
    // Air
    AIR(0, "Air", false, false, 0, 0, false),

    // Natural blocks
    STONE(1, "Stone", true, true, 1.5f, 15, false),
    GRASS(2, "Grass Block", true, true, 0.6f, 15, false),
    DIRT(3, "Dirt", true, true, 0.5f, 15, false),
    COBBLESTONE(4, "Cobblestone", true, true, 2.0f, 15, false),
    WOOD_PLANKS(5, "Wood Planks", true, true, 2.0f, 15, true),
    SAPLING(6, "Sapling", false, false, 0.0f, 0, false),
    BEDROCK(7, "Bedrock", true, true, -1.0f, 15, false),
    WATER(8, "Water", false, false, 100.0f, 3, false),
    WATER_STATIONARY(9, "Water", false, false, 100.0f, 3, false),
    LAVA(10, "Lava", false, false, 100.0f, 0, true),
    LAVA_STATIONARY(11, "Lava", false, false, 100.0f, 0, true),
    SAND(12, "Sand", true, true, 0.5f, 15, false),
    GRAVEL(13, "Gravel", true, true, 0.6f, 15, false),
    GOLD_ORE(14, "Gold Ore", true, true, 3.0f, 15, false),
    IRON_ORE(15, "Iron Ore", true, true, 3.0f, 15, false),
    COAL_ORE(16, "Coal Ore", true, true, 3.0f, 15, false),
    WOOD_LOG(17, "Wood", true, true, 2.0f, 15, true),
    LEAVES(18, "Leaves", true, false, 0.2f, 1, true),
    SPONGE(19, "Sponge", true, true, 0.6f, 15, false),
    GLASS(20, "Glass", true, false, 0.3f, 0, false),

    // Ore blocks
    LAPIS_ORE(21, "Lapis Lazuli Ore", true, true, 3.0f, 15, false),
    LAPIS_BLOCK(22, "Lapis Lazuli Block", true, true, 3.0f, 15, false),
    DISPENSER(23, "Dispenser", true, true, 3.5f, 15, false),
    SANDSTONE(24, "Sandstone", true, true, 0.8f, 15, false),
    NOTE_BLOCK(25, "Note Block", true, true, 0.8f, 15, true),

    // Decorative blocks
    WOOL_WHITE(35, "White Wool", true, true, 0.8f, 15, true),

    // Plants
    YELLOW_FLOWER(37, "Dandelion", false, false, 0.0f, 0, false),
    RED_FLOWER(38, "Poppy", false, false, 0.0f, 0, false),
    BROWN_MUSHROOM(39, "Brown Mushroom", false, false, 0.0f, 1, false),
    RED_MUSHROOM(40, "Red Mushroom", false, false, 0.0f, 1, false),

    // Building blocks
    GOLD_BLOCK(41, "Block of Gold", true, true, 3.0f, 15, false),
    IRON_BLOCK(42, "Block of Iron", true, true, 5.0f, 15, false),
    DOUBLE_SLAB(43, "Double Slab", true, true, 2.0f, 15, false),
    SLAB(44, "Slab", true, true, 2.0f, 15, false),
    BRICK_BLOCK(45, "Bricks", true, true, 2.0f, 15, false),
    TNT(46, "TNT", true, true, 0.0f, 15, true),
    BOOKSHELF(47, "Bookshelf", true, true, 1.5f, 15, true),
    MOSSY_COBBLESTONE(48, "Mossy Cobblestone", true, true, 2.0f, 15, false),
    OBSIDIAN(49, "Obsidian", true, true, 50.0f, 15, false),
    TORCH(50, "Torch", false, false, 0.0f, 14, false),

    // Interactive blocks
    CHEST(54, "Chest", true, false, 2.5f, 15, true),
    CRAFTING_TABLE(58, "Crafting Table", true, true, 2.5f, 15, true),
    FURNACE(61, "Furnace", true, true, 3.5f, 15, false),
    BURNING_FURNACE(62, "Burning Furnace", true, true, 3.5f, 13, false),

    // Redstone
    REDSTONE_ORE(73, "Redstone Ore", true, true, 3.0f, 15, false),
    GLOWING_REDSTONE_ORE(74, "Glowing Redstone Ore", true, true, 3.0f, 9, false),

    // Special blocks
    SNOW(78, "Snow", true, false, 0.1f, 15, false),
    ICE(79, "Ice", true, false, 0.5f, 3, false),
    SNOW_BLOCK(80, "Snow Block", true, true, 0.2f, 15, false),
    CACTUS(81, "Cactus", true, false, 0.4f, 15, false),
    CLAY(82, "Clay", true, true, 0.6f, 15, false),
    SUGAR_CANE(83, "Sugar Cane", false, false, 0.0f, 0, false),

    // Nether blocks
    NETHERRACK(87, "Netherrack", true, true, 0.4f, 15, false),
    SOUL_SAND(88, "Soul Sand", true, true, 0.5f, 15, false),
    GLOWSTONE(89, "Glowstone", true, false, 0.3f, 15, false),

    // Diamond
    DIAMOND_ORE(56, "Diamond Ore", true, true, 3.0f, 15, false),
    DIAMOND_BLOCK(57, "Block of Diamond", true, true, 5.0f, 15, false);

    private final int id;
    private final String name;
    private final boolean opaque;
    private final boolean solid;
    private final float hardness;
    private final int maxStackSize;
    private final boolean flammable;

    private String[] textureNames;

    BlockType(int id, String name, boolean opaque, boolean solid, float hardness, int maxStackSize, boolean flammable) {
        this.id = id;
        this.name = name;
        this.opaque = opaque;
        this.solid = solid;
        this.hardness = hardness;
        this.maxStackSize = maxStackSize;
        this.flammable = flammable;
        initTextures();
    }

    private void initTextures() {
        // Set texture names for each face (top, bottom, north, south, east, west)
        switch (this) {
            case GRASS:
                textureNames = new String[]{"grass_top", "dirt", "grass_side", "grass_side", "grass_side", "grass_side"};
                break;
            case WOOD_LOG:
                textureNames = new String[]{"log_oak_top", "log_oak_top", "log_oak", "log_oak", "log_oak", "log_oak"};
                break;
            case CRAFTING_TABLE:
                textureNames = new String[]{"crafting_table_top", "planks_oak", "crafting_table_side", "crafting_table_side", "crafting_table_front", "crafting_table_side"};
                break;
            case FURNACE:
                textureNames = new String[]{"furnace_top", "furnace_top", "furnace_side", "furnace_side", "furnace_side", "furnace_front_off"};
                break;
            case BURNING_FURNACE:
                textureNames = new String[]{"furnace_top", "furnace_top", "furnace_side", "furnace_side", "furnace_side", "furnace_front_on"};
                break;
            case TNT:
                textureNames = new String[]{"tnt_top", "tnt_bottom", "tnt_side", "tnt_side", "tnt_side", "tnt_side"};
                break;
            case SANDSTONE:
                textureNames = new String[]{"sandstone_top", "sandstone_bottom", "sandstone_normal", "sandstone_normal", "sandstone_normal", "sandstone_normal"};
                break;
            default:
                // Most blocks use the same texture on all sides
                String textureName = getDefaultTextureName();
                textureNames = new String[]{textureName, textureName, textureName, textureName, textureName, textureName};
                break;
        }
    }

    private String getDefaultTextureName() {
        switch (this) {
            case STONE: return "stone";
            case DIRT: return "dirt";
            case COBBLESTONE: return "cobblestone";
            case WOOD_PLANKS: return "planks_oak";
            case BEDROCK: return "bedrock";
            case WATER:
            case WATER_STATIONARY: return "water_still";
            case LAVA:
            case LAVA_STATIONARY: return "lava_still";
            case SAND: return "sand";
            case GRAVEL: return "gravel";
            case GOLD_ORE: return "gold_ore";
            case IRON_ORE: return "iron_ore";
            case COAL_ORE: return "coal_ore";
            case LEAVES: return "leaves_oak";
            case SPONGE: return "sponge";
            case GLASS: return "glass";
            case LAPIS_ORE: return "lapis_ore";
            case LAPIS_BLOCK: return "lapis_block";
            case DISPENSER: return "dispenser_front_horizontal";
            case NOTE_BLOCK: return "noteblock";
            case WOOL_WHITE: return "wool_colored_white";
            case GOLD_BLOCK: return "gold_block";
            case IRON_BLOCK: return "iron_block";
            case BRICK_BLOCK: return "brick";
            case BOOKSHELF: return "bookshelf";
            case MOSSY_COBBLESTONE: return "cobblestone_mossy";
            case OBSIDIAN: return "obsidian";
            case TORCH: return "torch_on";
            case CHEST: return "chest_front";
            case DIAMOND_ORE: return "diamond_ore";
            case DIAMOND_BLOCK: return "diamond_block";
            case REDSTONE_ORE: return "redstone_ore";
            case GLOWING_REDSTONE_ORE: return "redstone_ore";
            case SNOW: return "snow";
            case ICE: return "ice";
            case SNOW_BLOCK: return "snow";
            case CACTUS: return "cactus_side";
            case CLAY: return "clay";
            case NETHERRACK: return "netherrack";
            case SOUL_SAND: return "soul_sand";
            case GLOWSTONE: return "glowstone";
            default: return "missing_tile";
        }
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isOpaque() {
        return opaque;
    }

    public boolean isSolid() {
        return solid;
    }

    public float getHardness() {
        return hardness;
    }

    public int getMaxStackSize() {
        return maxStackSize;
    }

    public boolean isFlammable() {
        return flammable;
    }

    public String[] getTextureNames() {
        return textureNames;
    }

    public String getTextureName(BlockFace face) {
        return textureNames[face.ordinal()];
    }

    public Block.ItemDrop[] getDrops() {
        // Most blocks drop themselves
        if (this == GRASS) {
            return new Block.ItemDrop[]{new Block.ItemDrop(DIRT.getId(), 1, 1.0f)};
        } else if (this == STONE) {
            return new Block.ItemDrop[]{new Block.ItemDrop(COBBLESTONE.getId(), 1, 1.0f)};
        } else if (this == LEAVES) {
            return new Block.ItemDrop[]{
                new Block.ItemDrop(SAPLING.getId(), 1, 0.05f)
            };
        } else if (this == GLASS || this == ICE) {
            return new Block.ItemDrop[]{}; // Drops nothing
        } else if (this == COAL_ORE) {
            return new Block.ItemDrop[]{new Block.ItemDrop(263, 1, 1.0f)}; // Coal item
        } else {
            return new Block.ItemDrop[]{new Block.ItemDrop(id, 1, 1.0f)};
        }
    }

    public static BlockType getById(int id) {
        for (BlockType type : values()) {
            if (type.getId() == id) {
                return type;
            }
        }
        return AIR;
    }

    public enum BlockFace {
        TOP(0, 1, 0),
        BOTTOM(0, -1, 0),
        NORTH(0, 0, -1),
        SOUTH(0, 0, 1),
        EAST(1, 0, 0),
        WEST(-1, 0, 0);

        public final int offsetX;
        public final int offsetY;
        public final int offsetZ;

        BlockFace(int offsetX, int offsetY, int offsetZ) {
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
        }
    }
}