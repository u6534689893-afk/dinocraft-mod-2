package com.dinocraft.entity;

import com.dinocraft.registry.ModItems;
import com.dinocraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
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

import java.util.Comparator;
import java.util.List;

public class TriceratopsEntity extends PathfinderMob implements GeoEntity, DinoNeedsGoal.DinoNeedsHandler {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.triceratops.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.triceratops.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.triceratops.run");
    private static final RawAnimation ATTACK = RawAnimation.begin().then("animation.triceratops.attack", Animation.LoopType.PLAY_ONCE);
        private static final EntityDataAccessor<Boolean> DRINKING =
            SynchedEntityData.defineId(TriceratopsEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EATING =
            SynchedEntityData.defineId(TriceratopsEntity.class, EntityDataSerializers.BOOLEAN);
    private int handEatTicks = 0;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DRINKING, false);
        this.entityData.define(EATING, false);
    }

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

    private static final double FRONT_BLOCK_DOT = 0.4D;
    private static final float FRONT_DAMAGE_MULTIPLIER = 0.3F;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public TriceratopsEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ARMOR, 5.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.6D, true));
        this.goalSelector.addGoal(3, new HerdGoal(this));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(3, new DinoNeedsGoal(this,
                Set.of(Items.APPLE, Items.WHEAT, Items.CARROT, Items.MELON_SLICE, Items.OAK_LEAVES),
                2.5D, 1.5D));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(TriceratopsEntity.class));
    }

    public float getMaxUpStep() {
        return 1.25F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (from != null) {
            Vec3 view = this.getViewVector(1.0F).multiply(1.0D, 0.0D, 1.0D);
            Vec3 toSource = from.subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if (view.lengthSqr() > 1.0E-6D && toSource.lengthSqr() > 1.0E-6D
                    && view.normalize().dot(toSource.normalize()) > FRONT_BLOCK_DOT) {
                amount *= FRONT_DAMAGE_MULTIPLIER;
                this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.6F);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            if (!this.level().isClientSide) {
                this.triggerAnim("main", "attack");
            }
            Vec3 direction = target.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if (direction.lengthSqr() > 1.0E-4D) {
                direction = direction.normalize().scale(0.8D);
            }
            target.setDeltaMovement(target.getDeltaMovement().add(direction.x, 1.0D, direction.z));
            target.hurtMarked = true;
        }
        return hit;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        int meat = 2 + this.random.nextInt(3 + looting);
        this.spawnAtLocation(new ItemStack(ModItems.RAW_DINO_MEAT.get(), meat));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TRICERATOPS_CALL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TRICERATOPS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TRICERATOPS_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.TRICERATOPS_STEP.get(), 1.0F, 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::predicate)
                .triggerableAnim("attack", ATTACK));
    }

    private PlayState predicate(AnimationState<TriceratopsEntity> state) {
        if (state.isMoving()) {
            return state.setAndContinue(this.isAggressive() ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    static class HerdGoal extends Goal {
        private final TriceratopsEntity mob;
        private TriceratopsEntity leader;

        HerdGoal(TriceratopsEntity mob) {
            this.mob = mob;
        }

        @Override
        public boolean canUse() {
            if (this.mob.getRandom().nextInt(30) != 0) {
                return false;
            }
            List<TriceratopsEntity> herd = this.mob.level().getEntitiesOfClass(
                    TriceratopsEntity.class, this.mob.getBoundingBox().inflate(24.0D), other -> other != this.mob);
            TriceratopsEntity nearest = herd.stream()
                    .min(Comparator.comparingDouble(this.mob::distanceToSqr))
                    .orElse(null);
            if (nearest == null || this.mob.distanceToSqr(nearest) < 36.0D) {
                return false;
            }
            this.leader = nearest;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return this.leader != null
                    && this.leader.isAlive()
                    && this.mob.distanceToSqr(this.leader) > 16.0D
                    && !this.mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            this.mob.getNavigation().moveTo(this.leader, 0.8D);
        }

        @Override
        public void stop() {
            this.leader = null;
            this.mob.getNavigation().stop();
        }
    }
}
