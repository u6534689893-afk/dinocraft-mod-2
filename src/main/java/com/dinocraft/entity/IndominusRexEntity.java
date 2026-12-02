package com.dinocraft.entity;

import com.dinocraft.registry.ModItems;
import com.dinocraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.ForgeEventFactory;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Set;

import java.util.List;

public class IndominusRexEntity extends Monster implements GeoEntity, DinoNeedsGoal.DinoNeedsHandler {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.indominus_rex.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.indominus_rex.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.indominus_rex.run");
    private static final RawAnimation ATTACK = RawAnimation.begin().then("animation.indominus_rex.attack", Animation.LoopType.PLAY_ONCE);
    private static final RawAnimation ROAR = RawAnimation.begin().then("animation.indominus_rex.roar", Animation.LoopType.PLAY_ONCE);

    private static final EntityDataAccessor<Boolean> CAMOUFLAGED =
            SynchedEntityData.defineId(IndominusRexEntity.class, EntityDataSerializers.BOOLEAN);
        private static final EntityDataAccessor<Boolean> DRINKING =
            SynchedEntityData.defineId(IndominusRexEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EATING =
            SynchedEntityData.defineId(IndominusRexEntity.class, EntityDataSerializers.BOOLEAN);
    private int handEatTicks = 0;

    public boolean isDrinking() { return this.entityData.get(DRINKING); }
    @Override
    public void setDrinking(boolean drinking) { this.entityData.set(DRINKING, drinking); }

    public boolean isEating() { return this.entityData.get(EATING) || this.handEatTicks > 0; }
    @Override
    public void setEating(boolean eating) { this.entityData.set(EATING, eating); }

    @Override
    public boolean isBusyWithAction() {
        return this.getTarget() != null || this.handEatTicks > 0;
    }

    private static final double CLOAK_BREAK_DISTANCE_SQR = 7.0D * 7.0D;
    private static final int CLOAK_BLOCKED_AFTER_HIT_TICKS = 100;
    private static final int ROAR_COOLDOWN_TICKS = 400;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);

    private int cloakBlockedTicks = 0;
    private int roarCooldown = 0;

    public IndominusRexEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 250;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 350.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 48.0D)
                .add(Attributes.ARMOR, 10.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CAMOUFLAGED, false);
        this.entityData.define(DRINKING, false);
        this.entityData.define(EATING, false);
    }

    public boolean isCamouflaged() {
        return this.entityData.get(CAMOUFLAGED);
    }

    private void setCamouflaged(boolean camouflaged) {
        this.entityData.set(CAMOUFLAGED, camouflaged);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(3, new DinoNeedsGoal(this,
                Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, ModItems.RAW_DINO_MEAT.get()),
                2.2D, 1.5D));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        // The Indominus Rex attacks every other living creature, including the T-Rex.
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false,
                target -> !(target instanceof IndominusRexEntity) && !(target instanceof ArmorStand)));
    }

    public float getMaxUpStep() {
        return 2.0F;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        this.cloakBlockedTicks = CLOAK_BLOCKED_AFTER_HIT_TICKS;
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        this.cloakBlockedTicks = CLOAK_BLOCKED_AFTER_HIT_TICKS;
        if (!this.level().isClientSide) {
            this.triggerAnim("main", "attack");
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!this.level().isClientSide) {
            this.triggerAnim("main", "attack");
        }
        if (target instanceof LivingEntity living) {
            float healthBefore = living.getHealth();
            boolean hit = super.doHurtTarget(target);
            if (hit && healthBefore > 2.0F && living.getHealth() <= 0.0F) {
                living.setHealth(2.0F);
            }
            return hit;
        }
        return super.doHurtTarget(target);
    }

    public void roar() {
        if (this.level().isClientSide) {
            return;
        }
        this.roarCooldown = ROAR_COOLDOWN_TICKS;
        this.cloakBlockedTicks = Math.max(this.cloakBlockedTicks, 40);
        this.triggerAnim("main", "roar");
        this.level().playSound(null, this.blockPosition(), ModSounds.INDOMINUS_ROAR.get(), SoundSource.HOSTILE, 4.0F, 0.9F);
        List<Player> players = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(14.0D));
        for (Player player : players) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), this);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.roarCooldown > 0) {
            this.roarCooldown--;
        }
        if (this.cloakBlockedTicks > 0) {
            this.cloakBlockedTicks--;
        }

        LivingEntity target = this.getTarget();
        boolean shouldCloak = target != null
                && this.cloakBlockedTicks == 0
                && this.distanceToSqr(target) > CLOAK_BREAK_DISTANCE_SQR;
        if (shouldCloak != this.isCamouflaged()) {
            this.setCamouflaged(shouldCloak);
        }
        this.setShiftKeyDown(shouldCloak);

        if (target != null && this.tickCount % 4 == 0
                && ForgeEventFactory.getMobGriefingEvent(this.level(), this)) {
            this.smashBlocksAround();
        }
    }

    private static boolean isSmashable(BlockState state) {
        return state.is(BlockTags.LEAVES)
                || state.is(BlockTags.LOGS)
                || state.is(BlockTags.PLANKS)
                || state.is(BlockTags.WOODEN_DOORS)
                || state.is(BlockTags.WOODEN_FENCES)
                || state.is(Tags.Blocks.GLASS)
                || state.is(Tags.Blocks.GLASS_PANES);
    }

    private void smashBlocksAround() {
        AABB box = this.getBoundingBox().inflate(0.6D, 0.0D, 0.6D);
        int minX = (int) Math.floor(box.minX);
        int maxX = (int) Math.floor(box.maxX);
        int minY = (int) Math.floor(box.minY);
        int maxY = (int) Math.floor(box.maxY);
        int minZ = (int) Math.floor(box.minZ);
        int maxZ = (int) Math.floor(box.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = this.level().getBlockState(pos);
                    if (isSmashable(state)) {
                        this.level().destroyBlock(pos, true, this);
                    }
                }
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        this.spawnAtLocation(new ItemStack(ModItems.TREX_TOOTH.get(), 2 + this.random.nextInt(3 + looting)));
        this.spawnAtLocation(new ItemStack(ModItems.RAW_DINO_MEAT.get(), 4 + this.random.nextInt(5 + looting)));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.INDOMINUS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.INDOMINUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.INDOMINUS_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.INDOMINUS_STEP.get(), 1.0F, 0.9F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::predicate)
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("roar", ROAR));
    }

    private PlayState predicate(AnimationState<IndominusRexEntity> state) {
        if (state.isMoving()) {
            return state.setAndContinue(this.isAggressive() ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
