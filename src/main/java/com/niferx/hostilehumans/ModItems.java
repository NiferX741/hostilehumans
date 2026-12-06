package com.niferx.hostilehumans;

import net.minecraft.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HostileHumans.MODID);

    public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register("hostile_human_spawn_egg",
            () -> new ForgeSpawnEggItem(() -> ModEntities.HUMAN.get(), 0xE0AC69, 0x8B1E1E, new Item.Properties().tab(ModTabs.TAB)));

    private ModItems() {}
}
