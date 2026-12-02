package com.dinocraft.entity;

import com.dinocraft.registry.ModItems;
import com.dinocraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

import java.util.EnumSet;
import java.util.List;

public class VelociraptorEntity extends TamableAnimal implements GeoEntity, DinoNeedsGoal.DinoNeedsHandler {

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.velociraptor.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.velociraptor.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.velociraptor.run");
    private static final RawAnimation ATTACK = RawAnimation.begin().then("animation.velociraptor.attack", Animation.LoopType.PLAY_ONCE);
    private static final EntityDataAccessor<Boolean> DRINKING =
            SynchedEntityData.defineId(VelociraptorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EATING =
            SynchedEntityData.defineId(VelociraptorEntity.class, EntityDataSerializers.BOOLEAN);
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

    private static final double PACK_RANGE = 16.0D;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public VelociraptorEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        if (this.getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.38D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(2, new SurroundTargetGoal(this));
        this.goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.6F));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.4D, true));
        this.goalSelector.addGoal(5, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.2D, 8.0F, 2.0F, false));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(3, new DinoNeedsGoal(this,
                Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, ModItems.RAW_DINO_MEAT.get()),
                2.2D, 1.5D));

        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers(VelociraptorEntity.class));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> !this.isTame()));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Animal.class, 10, true, false,
                target -> !this.isTame() && (target instanceof Chicken || target instanceof Rabbit)));
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target);
        if (target != null && !this.level().isClientSide && !this.isTame()) {
            List<VelociraptorEntity> pack = this.level().getEntitiesOfClass(VelociraptorEntity.class,
                    this.getBoundingBox().inflate(PACK_RANGE),
                    other -> other != this && !other.isTame() && other.getTarget() == null);
            for (VelociraptorEntity member : pack) {
                member.setTarget(target);
            }
        }
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        if (!this.level().isClientSide) {
            this.triggerAnim("main", "attack");
        }
        return super.doHurtTarget(target);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    private static boolean isRawMeat(ItemStack stack) {
        return stack.is(ModItems.RAW_DINO_MEAT.get())
                || stack.is(Items.BEEF)
                || stack.is(Items.PORKCHOP)
                || stack.is(Items.CHICKEN)
                || stack.is(Items.MUTTON)
                || stack.is(Items.RABBIT);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!this.isTame()) {
            if (isRawMeat(stack)) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    if (this.random.nextInt(3) == 0) {
                        this.tame(player);
                        this.navigation.stop();
                        this.setTarget(null);
                        this.setOrderedToSit(false);
                        this.level().broadcastEntityEvent(this, (byte) 7);
                    } else {
                        this.level().broadcastEntityEvent(this, (byte) 6);
                    }
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            return InteractionResult.PASS;
        }

        if (this.isOwnedBy(player)) {
            if (isRawMeat(stack) && this.getHealth() < this.getMaxHealth()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.heal(6.0F);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
                if (!this.level().isClientSide) {
                    this.setOrderedToSit(!this.isOrderedToSit());
                    this.jumping = false;
                    this.navigation.stop();
                    this.setTarget(null);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        int meat = 1 + this.random.nextInt(2 + looting);
        this.spawnAtLocation(new ItemStack(ModItems.RAW_DINO_MEAT.get(), meat));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.RAPTOR_HISS.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.RAPTOR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.RAPTOR_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.RAPTOR_STEP.get(), 0.4F, 1.2F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::predicate)
                .triggerableAnim("attack", ATTACK));
    }

    private PlayState predicate(AnimationState<VelociraptorEntity> state) {
        if (state.isMoving()) {
            return state.setAndContinue(this.isAggressive() ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /** Each pack member circles the target from its own angle before closing in. */
    static class SurroundTargetGoal extends Goal {
        private static final double SURROUND_RADIUS = 4.0D;
        private static final double CLOSE_IN_DISTANCE_SQR = 25.0D;

        private final VelociraptorEntity raptor;
        private int repathTimer;

        SurroundTargetGoal(VelociraptorEntity raptor) {
            this.raptor = raptor;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.raptor.getTarget();
            if (target == null || this.raptor.isTame()
                    || this.raptor.distanceToSqr(target) <= CLOSE_IN_DISTANCE_SQR) {
                return false;
            }
            List<VelociraptorEntity> pack = this.raptor.level().getEntitiesOfClass(VelociraptorEntity.class,
                    this.raptor.getBoundingBox().inflate(PACK_RANGE), other -> other != this.raptor && !other.isTame());
            return !pack.isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public void tick() {
            LivingEntity target = this.raptor.getTarget();
            if (target == null) {
                return;
            }
            this.repathTimer--;
            if (this.repathTimer <= 0) {
                this.repathTimer = 10;
                double angle = (Math.floorMod(this.raptor.getUUID().hashCode(), 8)) * (Math.PI / 4.0D);
                Vec3 spot = target.position().add(Math.cos(angle) * SURROUND_RADIUS, 0.0D, Math.sin(angle) * SURROUND_RADIUS);
                this.raptor.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.5D);
            }
        }

        @Override
        public void stop() {
            this.raptor.getNavigation().stop();
        }
    }
}
