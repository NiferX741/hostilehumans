package com.niferx.hostilehumans.entity;

import com.google.common.collect.Multimap;
import com.niferx.hostilehumans.GivenNames;
import com.niferx.hostilehumans.PlayerSkins;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ILivingEntityData;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.AttributeModifierMap;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.entity.ai.goal.HurtByTargetGoal;
import net.minecraft.entity.ai.goal.LookAtGoal;
import net.minecraft.entity.ai.goal.LookRandomlyGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.NearestAttackableTargetGoal;
import net.minecraft.entity.ai.goal.OpenDoorGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WaterAvoidingRandomWalkingGoal;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.IDyeableArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.IServerWorld;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import javax.annotation.Nullable;
import java.util.HashSet;

public class HostileHumanEntity extends MonsterEntity {
    private static final DataParameter<String> SKIN = EntityDataManager.defineId(HostileHumanEntity.class, DataSerializers.STRING);
    private static final Item[] WEAPONS = {
            Items.WOODEN_SWORD, Items.STONE_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.STONE_AXE, Items.IRON_AXE
    };
    private static final EquipmentSlotType[] ARMOR_SLOTS = {
            EquipmentSlotType.HEAD, EquipmentSlotType.CHEST, EquipmentSlotType.LEGS, EquipmentSlotType.FEET
    };
    private static final Item[][] ARMOR = {
            {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
            {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
            {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS},
            {Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS},
            {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS}
    };
    private static final int[] LEATHER_COLORS = {
            0x8B4513, 0x3F2A1D, 0xC4A484, 0x1C1C1C, 0x6B2D2D,
            0x2E4A2E, 0x1E3A5F, 0x5C4A1F, 0x4A3728, 0x7A1F1F,
            0xD8D8D8, 0x3D3D3D, 0x6A4A2A
    };

    @Nullable
    private BlockPos home;

    public HostileHumanEntity(EntityType<? extends HostileHumanEntity> type, World world) {
        super(type, world);
        this.setCustomNameVisible(true);
    }

    public static AttributeModifierMap.MutableAttribute createAttributes() {
        return MonsterEntity.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.ARMOR, 0.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SKIN, "");
    }

    public String getSkinName() {
        String skin = this.entityData.get(SKIN);
        return skin == null ? "" : skin;
    }

    public void setSkinName(String skin) {
        this.entityData.set(SKIN, skin == null ? "" : skin);
    }

    public void setHome(BlockPos pos) {
        this.home = pos.immutable();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new SwimGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new FleeWhenOutmatchedGoal(this, 14.0F, 1.05D, 1.35D));
        this.goalSelector.addGoal(3, new MeleeUnlessOutmatchedGoal(this, 1.15D));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomWalkingGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtGoal(this, PlayerEntity.class, 12.0F));
        this.goalSelector.addGoal(8, new LookRandomlyGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(HostileHumanEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, PlayerEntity.class, 4, false, false, entity -> {
            return entity instanceof PlayerEntity && !this.shouldFleeFrom((PlayerEntity) entity);
        }));
    }

    private boolean shouldFleeFrom(PlayerEntity player) {
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
            return false;
        }
        if (gearScore(player) <= gearScore(this)) {
            return false;
        }
        return this.isWatchedBy(player);
    }

    private boolean isWatchedBy(PlayerEntity player) {
        Vector3d look = player.getLookAngle();
        double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
        if (lookLen < 1.0E-4D) {
            return false;
        }
        double dx = this.getX() - player.getX();
        double dz = this.getZ() - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist < 0.5D) {
            return true;
        }
        double dot = (look.x / lookLen) * (dx / dist) + (look.z / lookLen) * (dz / dist);
        return dot > 0.3D;
    }

    private static double gearScore(LivingEntity entity) {
        double weapon = 0.0D;
        Multimap<Attribute, AttributeModifier> modifiers = entity.getMainHandItem().getAttributeModifiers(EquipmentSlotType.MAINHAND);
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_DAMAGE)) {
            weapon += modifier.getAmount();
        }
        return entity.getArmorValue() + entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS) + weapon;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level.isClientSide && this.home != null && this.getTarget() == null && !this.fleeingNearbyPlayer()) {
            double distance = this.distanceToSqr(this.home.getX() + 0.5D, this.home.getY(), this.home.getZ() + 0.5D);
            if (distance > 24.0D * 24.0D) {
                this.getNavigation().moveTo(this.home.getX() + 0.5D, this.home.getY(), this.home.getZ() + 0.5D, 0.9D);
            }
        }
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected int getExperienceReward(PlayerEntity player) {
        return 5 + this.random.nextInt(4);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.random.nextFloat() < 0.45F) {
            this.spawnAtLocation(Items.BREAD);
        }
    }

    @Override
    public ILivingEntityData finalizeSpawn(IServerWorld world, DifficultyInstance difficulty, SpawnReason reason, @Nullable ILivingEntityData data, @Nullable CompoundNBT tag) {
        data = super.finalizeSpawn(world, difficulty, reason, data, tag);
        if (!this.level.isClientSide) {
            if (this.level instanceof ServerWorld) {
                ServerWorld serverWorld = (ServerWorld) this.level;
                for (ServerPlayerEntity player : serverWorld.getServer().getPlayerList().getPlayers()) {
                    PlayerSkins.note(player.getGameProfile().getName());
                }
            }
            if (this.getCustomName() == null) {
                this.setCustomName(new StringTextComponent(GivenNames.pick(this.random, new HashSet<String>())));
            }
            this.setCustomNameVisible(true);
            if (this.getSkinName().isEmpty()) {
                this.setSkinName(PlayerSkins.pick(this.random, new HashSet<String>()));
            }
            if (this.getMainHandItem().isEmpty()) {
                Item weapon = WEAPONS[this.random.nextInt(WEAPONS.length)];
                this.setItemSlot(EquipmentSlotType.MAINHAND, new ItemStack(weapon));
                this.setDropChance(EquipmentSlotType.MAINHAND, 0.25F);
            }
            this.equipRandomArmor();
            if (this.home == null) {
                this.home = this.blockPosition();
            }
            this.setPersistenceRequired();
        }
        return data;
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Skin", this.getSkinName());
        if (this.home != null) {
            tag.putInt("HomeX", this.home.getX());
            tag.putInt("HomeY", this.home.getY());
            tag.putInt("HomeZ", this.home.getZ());
        }
        tag.putBoolean("Geared", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        this.setSkinName(tag.getString("Skin"));
        if (tag.contains("HomeX")) {
            this.home = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
        this.setCustomNameVisible(true);
        this.setPersistenceRequired();
        if (!tag.contains("Geared")) {
            this.equipRandomArmor();
        }
    }

    private void equipRandomArmor() {
        int tier = this.rollArmorTier();
        int dyed = tier == 0 ? LEATHER_COLORS[this.random.nextInt(LEATHER_COLORS.length)] : -1;
        boolean any = false;
        for (int i = 0; i < ARMOR_SLOTS.length; i++) {
            if (!this.getItemBySlot(ARMOR_SLOTS[i]).isEmpty()) {
                any = true;
                continue;
            }
            if (this.random.nextFloat() > 0.78F) {
                continue;
            }
            this.setItemSlot(ARMOR_SLOTS[i], this.armorPiece(tier, i, dyed));
            this.setDropChance(ARMOR_SLOTS[i], 0.2F);
            any = true;
        }
        if (!any) {
            this.setItemSlot(EquipmentSlotType.CHEST, this.armorPiece(tier, 1, dyed));
            this.setDropChance(EquipmentSlotType.CHEST, 0.2F);
        }
    }

    private ItemStack armorPiece(int tier, int slot, int dyed) {
        ItemStack stack = new ItemStack(ARMOR[tier][slot]);
        if (dyed >= 0 && stack.getItem() instanceof IDyeableArmorItem) {
            ((IDyeableArmorItem) stack.getItem()).setColor(stack, dyed);
        }
        return stack;
    }

    private int rollArmorTier() {
        float roll = this.random.nextFloat();
        if (roll < 0.38F) {
            return 0;
        }
        if (roll < 0.58F) {
            return 1;
        }
        if (roll < 0.82F) {
            return 2;
        }
        if (roll < 0.93F) {
            return 3;
        }
        return 4;
    }

    private boolean fleeingNearbyPlayer() {
        return !this.level.getEntitiesOfClass(PlayerEntity.class, this.getBoundingBox().inflate(16.0D), this::shouldFleeFrom).isEmpty();
    }

    private static final class MeleeUnlessOutmatchedGoal extends MeleeAttackGoal {
        private final HostileHumanEntity human;

        private MeleeUnlessOutmatchedGoal(HostileHumanEntity human, double speed) {
            super(human, speed, true);
            this.human = human;
        }

        @Override
        public boolean canUse() {
            return !this.outmatched() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.outmatched() && super.canContinueToUse();
        }

        private boolean outmatched() {
            LivingEntity target = this.human.getTarget();
            return target instanceof PlayerEntity && this.human.shouldFleeFrom((PlayerEntity) target);
        }
    }

    private static final class FleeWhenOutmatchedGoal extends AvoidEntityGoal<PlayerEntity> {
        private final HostileHumanEntity human;

        private FleeWhenOutmatchedGoal(HostileHumanEntity human, float maxDistance, double walkSpeed, double sprintSpeed) {
            super(human, PlayerEntity.class, maxDistance, walkSpeed, sprintSpeed, (LivingEntity living) -> {
                return living instanceof PlayerEntity && human.shouldFleeFrom((PlayerEntity) living);
            });
            this.human = human;
        }

        @Override
        public boolean canContinueToUse() {
            if (this.toAvoid == null || !this.human.shouldFleeFrom(this.toAvoid)) {
                return false;
            }
            return super.canContinueToUse();
        }
    }
}
