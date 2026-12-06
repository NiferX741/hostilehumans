package com.niferx.hostilehumans;

import com.niferx.hostilehumans.entity.HostileHumanEntity;
import net.minecraft.entity.EntityClassification;
import net.minecraft.entity.EntityType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITIES, HostileHumans.MODID);

    public static final RegistryObject<EntityType<HostileHumanEntity>> HUMAN = ENTITIES.register("hostile_human",
            () -> EntityType.Builder.of(HostileHumanEntity::new, EntityClassification.MONSTER)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(HostileHumans.MODID + ":hostile_human"));

    private ModEntities() {}

    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(HUMAN.get(), HostileHumanEntity.createAttributes().build());
    }
}
