package com.niferx.hostilehumans;

import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;

public final class ModTabs {
    public static final ItemGroup TAB = new ItemGroup(HostileHumans.MODID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ModItems.SPAWN_EGG.get());
        }
    };

    private ModTabs() {}
}
