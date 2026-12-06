package com.niferx.hostilehumans;

import com.niferx.hostilehumans.world.HousePiece;
import com.niferx.hostilehumans.world.ModStructures;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(HostileHumans.MODID)
public class HostileHumans {
    public static final String MODID = "hostilehumans";
    public static final Logger LOG = LogManager.getLogger();

    public HostileHumans() {
        HousePiece.register();
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ModItems.ITEMS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModStructures.STRUCTURES.register(bus);
        bus.addListener(this::common);
        bus.addListener(ModEntities::attributes);
    }

    private void common(FMLCommonSetupEvent event) {
        event.enqueueWork(ModStructures::setup);
    }
}
