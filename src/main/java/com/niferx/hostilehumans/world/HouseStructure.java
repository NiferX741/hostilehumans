package com.niferx.hostilehumans.world;

import com.niferx.hostilehumans.HostileHumans;
import net.minecraft.util.SharedSeedRandom;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.provider.BiomeProvider;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.feature.structure.StructureStart;
import net.minecraft.world.gen.feature.template.TemplateManager;

public class HouseStructure extends Structure<NoFeatureConfig> {
    public HouseStructure() {
        super(NoFeatureConfig.CODEC);
    }

    @Override
    public GenerationStage.Decoration step() {
        return GenerationStage.Decoration.SURFACE_STRUCTURES;
    }

    @Override
    protected boolean isFeatureChunk(ChunkGenerator generator, BiomeProvider biomes, long seed, SharedSeedRandom random, int chunkX, int chunkZ, Biome biome, ChunkPos pos, NoFeatureConfig config) {
        Biome.Category category = biome.getBiomeCategory();
        if (category == Biome.Category.RIVER || category == Biome.Category.BEACH) {
            return true;
        }
        int x = (chunkX << 4) + 8;
        int z = (chunkZ << 4) + 8;
        int top = generator.getBaseHeight(x, z, Heightmap.Type.WORLD_SURFACE_WG);
        if (top <= generator.getSeaLevel() + 1) {
            return false;
        }
        net.minecraft.block.BlockState ground = generator.getBaseColumn(x, z).getBlockState(new net.minecraft.util.math.BlockPos(x, top - 1, z));
        return ground.getFluidState().isEmpty() && ground.getMaterial().blocksMotion();
    }

    @Override
    public IStartFactory<NoFeatureConfig> getStartFactory() {
        return Start::new;
    }

    public static class Start extends StructureStart<NoFeatureConfig> {
        public Start(Structure<NoFeatureConfig> structure, int chunkX, int chunkZ, MutableBoundingBox box, int references, long seed) {
            super(structure, chunkX, chunkZ, box, references, seed);
        }

        @Override
        public void generatePieces(DynamicRegistries registries, ChunkGenerator generator, TemplateManager templates, int chunkX, int chunkZ, Biome biome, NoFeatureConfig config) {
            String schematic = Schematics.choose(biome, this.random);
            Schematics.Plan plan = Schematics.get(schematic);
            int rotation = this.random.nextInt(4);
            int sizeX = (rotation & 1) == 1 ? plan.length : plan.width;
            int sizeZ = (rotation & 1) == 1 ? plan.width : plan.length;
            int originX = (chunkX << 4) + 8 - sizeX / 2;
            int originZ = (chunkZ << 4) + 8 - sizeZ / 2;
            int samples = 0;
            int total = 0;
            for (int dx = 0; dx < sizeX; dx += 4) {
                for (int dz = 0; dz < sizeZ; dz += 4) {
                    total += generator.getBaseHeight(originX + dx, originZ + dz, Heightmap.Type.WORLD_SURFACE_WG);
                    samples++;
                }
            }
            int surface = samples == 0 ? generator.getSeaLevel() : total / samples;
            Biome.Category category = biome.getBiomeCategory();
            if (category != Biome.Category.RIVER && category != Biome.Category.BEACH && surface <= generator.getSeaLevel() + 1) {
                return;
            }
            int floorY = surface - Math.max(1, plan.doorY);
            if (floorY < 2) {
                floorY = 2;
            }
            if (floorY + plan.height > 255) {
                floorY = 255 - plan.height;
            }
            this.pieces.add(new HousePiece(originX, floorY, originZ, schematic, rotation));
            this.calculateBoundingBox();
            HostileHumans.LOG.debug("Maison {} a {} {} {}", schematic, originX, floorY, originZ);
        }
    }
}
