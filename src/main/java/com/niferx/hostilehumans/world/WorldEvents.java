package com.niferx.hostilehumans.world;

import com.niferx.hostilehumans.HostileHumans;
import com.niferx.hostilehumans.PlayerSkins;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.feature.structure.Structure;
import net.minecraft.world.gen.settings.StructureSeparationSettings;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = HostileHumans.MODID)
public final class WorldEvents {
    private WorldEvents() {}

    @SubscribeEvent
    public static void biomes(BiomeLoadingEvent event) {
        if (ModStructures.CONFIGURED_HOUSE == null || event.getCategory() == null) {
            return;
        }
        Biome.Category category = event.getCategory();
        if (category == Biome.Category.OCEAN || category == Biome.Category.NETHER
                || category == Biome.Category.THEEND || category == Biome.Category.NONE) {
            return;
        }
        event.getGeneration().getStructures().add(() -> ModStructures.CONFIGURED_HOUSE);
    }

    @SubscribeEvent
    public static void worlds(WorldEvent.Load event) {
        if (!(event.getWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld world = (ServerWorld) event.getWorld();
        if (!World.OVERWORLD.equals(world.dimension())) {
            return;
        }
        StructureSeparationSettings settings = ModStructures.separation();
        if (settings == null) {
            return;
        }
        ChunkGenerator generator = world.getChunkSource().getGenerator();
        Structure<?> house = ModStructures.HOUSE.get();
        Map<Structure<?>, StructureSeparationSettings> config = generator.getSettings().structureConfig();
        if (config.containsKey(house)) {
            return;
        }
        if (config instanceof com.google.common.collect.ImmutableMap) {
            Map<Structure<?>, StructureSeparationSettings> copy = new HashMap<Structure<?>, StructureSeparationSettings>(config);
            copy.put(house, settings);
            generator.getSettings().structureConfig = copy;
        } else {
            config.put(house, settings);
        }
    }

    @SubscribeEvent
    public static void join(PlayerEvent.PlayerLoggedInEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player.getGameProfile() != null) {
            PlayerSkins.note(player.getGameProfile().getName());
        }
    }
}
