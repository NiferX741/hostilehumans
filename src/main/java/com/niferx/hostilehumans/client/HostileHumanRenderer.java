package com.niferx.hostilehumans.client;

import com.niferx.hostilehumans.entity.HostileHumanEntity;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.BipedRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.client.renderer.entity.layers.BipedArmorLayer;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import com.mojang.blaze3d.matrix.MatrixStack;

public class HostileHumanRenderer extends BipedRenderer<HostileHumanEntity, PlayerModel<HostileHumanEntity>> {
    private final PlayerModel<HostileHumanEntity> wide;
    private final PlayerModel<HostileHumanEntity> slim;

    public HostileHumanRenderer(EntityRendererManager manager) {
        super(manager, new PlayerModel<>(0.0F, false), 0.5F);
        this.wide = this.model;
        this.slim = new PlayerModel<>(0.0F, true);
        this.addLayer(new BipedArmorLayer<>(this, new BipedModel<>(0.5F), new BipedModel<>(1.0F)));
    }

    @Override
    public void render(HostileHumanEntity entity, float yaw, float partialTicks, MatrixStack stack, IRenderTypeBuffer buffer, int light) {
        PlayerModel<HostileHumanEntity> active = SkinCache.slim(entity.getSkinName()) ? this.slim : this.wide;
        this.model = active;
        ItemStack held = entity.getMainHandItem();
        active.rightArmPose = held.isEmpty() ? BipedModel.ArmPose.EMPTY : BipedModel.ArmPose.ITEM;
        active.leftArmPose = BipedModel.ArmPose.EMPTY;
        super.render(entity, yaw, partialTicks, stack, buffer, light);
    }

    @Override
    protected void scale(HostileHumanEntity entity, MatrixStack stack, float partialTicks) {
        stack.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    public ResourceLocation getTextureLocation(HostileHumanEntity entity) {
        return SkinCache.resolve(entity.getSkinName(), entity.getId());
    }

    @Override
    protected boolean shouldShowName(HostileHumanEntity entity) {
        return entity.hasCustomName();
    }
}
