package com.niferx.hostilehumans.world;

import com.niferx.hostilehumans.HostileHumans;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.ListNBT;
import net.minecraft.state.Property;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Maisons lues depuis les schématiques (moulin, cabane de pêche, maison, tour, cabane).
 * Les blocs absents de Minecraft 1.16.5 sont remplacés au moment de la conversion.
 */
public final class Schematics {
    private static final Map<String, Plan> LOADED = new HashMap<String, Plan>();

    private Schematics() {}

    public static final class Plan {
        public final String id;
        public final int width;
        public final int height;
        public final int length;
        public final int doorX;
        public final int doorY;
        public final int doorZ;
        public final Direction doorFacing;
        public final int[][] spawns;
        public final BlockState[] palette;
        public final int[] blocks;

        Plan(String id, int width, int height, int length, int doorX, int doorY, int doorZ, Direction doorFacing,
                int[][] spawns, BlockState[] palette, int[] blocks) {
            this.id = id;
            this.width = width;
            this.height = height;
            this.length = length;
            this.doorX = doorX;
            this.doorY = doorY;
            this.doorZ = doorZ;
            this.doorFacing = doorFacing;
            this.spawns = spawns;
            this.palette = palette;
            this.blocks = blocks;
        }

        public BlockState stateAt(int x, int y, int z) {
            int index = (y * this.length + z) * this.width + x;
            if (index < 0 || index >= this.blocks.length) {
                return Blocks.AIR.defaultBlockState();
            }
            return this.palette[this.blocks[index]];
        }
    }

    public static Plan get(String id) {
        Plan plan = LOADED.get(id);
        if (plan == null) {
            plan = load(id);
            LOADED.put(id, plan);
        }
        return plan;
    }

    public static String choose(Biome biome, Random random) {
        Biome.Category category = biome.getBiomeCategory();
        if (category == Biome.Category.RIVER) {
            return "watermill";
        }
        if (category == Biome.Category.BEACH) {
            return "fisher";
        }
        if (category == Biome.Category.TAIGA || category == Biome.Category.EXTREME_HILLS || category == Biome.Category.ICY) {
            return "cabin";
        }
        if (category == Biome.Category.DESERT || category == Biome.Category.MESA) {
            return "tower";
        }
        if (category == Biome.Category.PLAINS) {
            return random.nextBoolean() ? "tower" : "house";
        }
        if ((category == Biome.Category.FOREST || category == Biome.Category.SWAMP) && random.nextInt(5) == 0) {
            return "tower";
        }
        return "house";
    }

    public static int[] rotate(int x, int z, int rotation, int width, int length) {
        switch (rotation & 3) {
            case 1:
                return new int[] {-z + length - 1, x};
            case 2:
                return new int[] {-x + width - 1, -z + length - 1};
            case 3:
                return new int[] {z, -x + width - 1};
            default:
                return new int[] {x, z};
        }
    }

    private static Plan load(String id) {
        String path = "/data/hostilehumans/houses/" + id + ".nbt";
        InputStream in = Schematics.class.getResourceAsStream(path);
        if (in == null) {
            HostileHumans.LOG.error("Schématique introuvable: {}", path);
            return empty(id);
        }
        try {
            CompoundNBT root = CompressedStreamTools.readCompressed(in);
            int width = root.getInt("Width");
            int height = root.getInt("Height");
            int length = root.getInt("Length");
            ListNBT paletteList = root.getList("Palette", 10);
            BlockState[] palette = new BlockState[paletteList.size()];
            for (int i = 0; i < paletteList.size(); i++) {
                palette[i] = resolve(paletteList.getCompound(i));
            }
            ListNBT spawns = root.getList("Spawns", 11);
            int[][] spots = new int[spawns.size()][];
            for (int i = 0; i < spawns.size(); i++) {
                int[] spot = spawns.getIntArray(i);
                spots[i] = spot.length >= 3 ? spot : new int[] {width / 2, 1, length / 2};
            }
            Direction facing = Direction.byName(root.getString("DoorFacing"));
            if (facing == null || facing.getAxis().isVertical()) {
                facing = Direction.NORTH;
            }
            return new Plan(id, width, height, length, root.getInt("DoorX"), root.getInt("DoorY"), root.getInt("DoorZ"),
                    facing, spots, palette, root.getIntArray("Blocks"));
        } catch (Exception e) {
            HostileHumans.LOG.error("Schématique illisible: {}", id, e);
            return empty(id);
        } finally {
            try {
                in.close();
            } catch (Exception ignored) {
                // Le flux est déjà fermé.
            }
        }
    }

    private static Plan empty(String id) {
        return new Plan(id, 1, 1, 1, 0, 0, 0, Direction.NORTH, new int[0][], new BlockState[] {Blocks.AIR.defaultBlockState()}, new int[] {0});
    }

    private static BlockState resolve(CompoundNBT entry) {
        ResourceLocation name = new ResourceLocation(entry.getString("Name"));
        Block block = ForgeRegistries.BLOCKS.containsKey(name) ? ForgeRegistries.BLOCKS.getValue(name) : Blocks.AIR;
        if (block == null) {
            block = Blocks.AIR;
        }
        BlockState state = block.defaultBlockState();
        CompoundNBT properties = entry.getCompound("Properties");
        for (String key : properties.getAllKeys()) {
            state = apply(state, key, properties.getString(key));
        }
        return state;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState apply(BlockState state, String key, String value) {
        Property property = state.getBlock().getStateDefinition().getProperty(key);
        if (property == null) {
            return state;
        }
        Optional parsed = property.getValue(value);
        if (!parsed.isPresent()) {
            return state;
        }
        return state.setValue(property, (Comparable) parsed.get());
    }
}
