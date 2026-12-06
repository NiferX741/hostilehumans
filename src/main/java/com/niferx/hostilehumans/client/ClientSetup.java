package com.niferx.hostilehumans.client;

import com.niferx.hostilehumans.HostileHumans;
import com.niferx.hostilehumans.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HostileHumans.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void client(FMLClientSetupEvent event) {
        // Must run in the event itself. enqueueWork runs after Forge copies
        // RenderingRegistry into EntityRendererManager, so a late registration
        // leaves this entity with a null renderer and crashes on render.
        RenderingRegistry.registerEntityRenderingHandler(ModEntities.HUMAN.get(), HostileHumanRenderer::new);
        event.enqueueWork(SkinCache::prefetchConfigured);
    }
}
