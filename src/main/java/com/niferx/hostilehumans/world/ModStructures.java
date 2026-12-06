package com.niferx.hostilehumans.world;

import com.google.common.collect.ImmutableMap;
import com.niferx.hostilehumans.Config;
import com.niferx.hostilehumans.HostileHumans;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.gen.FlatGenerationSettings;
import net.minecraft.world.gen.feature.NoFeatureConfig;
import net.minecraft.world.gen.feature.StructureFeature;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.settings.DimensionStructuresSettings;
import net.minecraft.world.gen.settings.StructureSeparationSettings;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;

public final class ModStructures {
    public static final DeferredRegister<Structure<?>> STRUCTURES = DeferredRegister.create(ForgeRegistries.STRUCTURE_FEATURES, HostileHumans.MODID);
    public static final RegistryObject<Structure<NoFeatureConfig>> HOUSE = STRUCTURES.register("house", HouseStructure::new);

    public static StructureFeature<?, ?> CONFIGURED_HOUSE;
    private static StructureSeparationSettings separation;

    private ModStructures() {}

    public static void setup() {
        Structure<NoFeatureConfig> house = HOUSE.get();
        int spacing = Math.max(Config.SEPARATION.get() + 1, Config.SPACING.get());
        int min = Math.min(Config.SEPARATION.get(), spacing - 1);
        separation = new StructureSeparationSettings(spacing, min, 182736455);

        Structure.STRUCTURES_REGISTRY.put(house.getRegistryName().toString(), house);

        Map<Structure<?>, StructureSeparationSettings> defaults = new HashMap<Structure<?>, StructureSeparationSettings>(DimensionStructuresSettings.DEFAULTS);
        defaults.put(house, separation);
        DimensionStructuresSettings.DEFAULTS = ImmutableMap.copyOf(defaults);

        CONFIGURED_HOUSE = house.configured(NoFeatureConfig.INSTANCE);
        Registry.register(WorldGenRegistries.CONFIGURED_STRUCTURE_FEATURE, new ResourceLocation(HostileHumans.MODID, "house"), CONFIGURED_HOUSE);

        Map<Structure<?>, StructureFeature<?, ?>> flat = new HashMap<Structure<?>, StructureFeature<?, ?>>(FlatGenerationSettings.STRUCTURE_FEATURES);
        flat.put(house, CONFIGURED_HOUSE);
        FlatGenerationSettings.STRUCTURE_FEATURES = flat;

        HostileHumans.LOG.info("Maisons enregistrees, espacement {} chunks", spacing);
    }

    public static StructureSeparationSettings separation() {
        return separation;
    }
}
