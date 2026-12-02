package com.dinocraft.entity;

import com.dinocraft.registry.ModItems;
import com.dinocraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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

import java.util.EnumSet;
import java.util.List;

public class TRexEntity extends Monster implements GeoEntity, DinoNeedsGoal.DinoNeedsHandler {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.trex.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.trex.walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.trex.run");
    private static final RawAnimation ATTACK = RawAnimation.begin().then("animation.trex.attack", Animation.LoopType.PLAY_ONCE);
    private static final RawAnimation ROAR = RawAnimation.begin().then("animation.trex.roar", Animation.LoopType.PLAY_ONCE);
        private static final EntityDataAccessor<Boolean> DRINKING =
            SynchedEntityData.defineId(TRexEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EATING =
            SynchedEntityData.defineId(TRexEntity.class, EntityDataSerializers.BOOLEAN);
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

    private static final int ROAR_DURATION_TICKS = 50;
    private static final int ROAR_COOLDOWN_TICKS = 300;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int roarTicks = 0;
    private int roarCooldown = 0;

    public TRexEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 150.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 18.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.ARMOR, 6.0D);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RoarGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(3, new DinoNeedsGoal(this,
                Set.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, ModItems.RAW_DINO_MEAT.get()),
                2.2D, 1.5D));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                target -> !(target instanceof TRexEntity) && !(target instanceof Monster)));
    }

    public float getMaxUpStep() {
        return 1.5F;
    }

    public boolean isRoaring() {
        return this.roarTicks > 0;
    }

    public boolean canRoar() {
        return this.roarCooldown <= 0 && this.roarTicks <= 0;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (!this.level().isClientSide) {
            this.triggerAnim("main", "attack");
        }
        return super.doHurtTarget(target);
    }

    public void roar() {
        if (this.level().isClientSide) {
            return;
        }
        this.roarTicks = ROAR_DURATION_TICKS;
        this.roarCooldown = ROAR_COOLDOWN_TICKS;
        this.triggerAnim("main", "roar");
        this.level().playSound(null, this.blockPosition(), ModSounds.TREX_ROAR.get(), SoundSource.HOSTILE, 3.0F, 1.0F);

        AABB area = this.getBoundingBox().inflate(10.0D);
        List<LivingEntity> victims = this.level().getEntitiesOfClass(LivingEntity.class, area,
                e -> e != this && !(e instanceof TRexEntity));
        for (LivingEntity victim : victims) {
            Vec3 push = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            if (push.lengthSqr() > 0.0001D) {
                push = push.normalize().scale(1.2D);
            }
            victim.setDeltaMovement(victim.getDeltaMovement().add(push.x, 0.4D, push.z));
            victim.hurtMarked = true;
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.roarTicks > 0) {
            this.roarTicks--;
        }
        if (this.roarCooldown > 0) {
            this.roarCooldown--;
        }
        if (!this.level().isClientSide && this.tickCount % 5 == 0
                && this.getDeltaMovement().horizontalDistanceSqr() > 0.0004D
                && ForgeEventFactory.getMobGriefingEvent(this.level(), this)) {
            this.breakLeavesAround();
        }
    }

    private void breakLeavesAround() {
        AABB box = this.getBoundingBox().inflate(0.4D, 0.0D, 0.4D);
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
                    if (state.is(BlockTags.LEAVES)) {
                        this.level().destroyBlock(pos, true, this);
                    }
                }
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        int teeth = 1 + this.random.nextInt(3 + looting);
        this.spawnAtLocation(new net.minecraft.world.item.ItemStack(ModItems.TREX_TOOTH.get(), teeth));
        int meat = 2 + this.random.nextInt(4 + looting);
        this.spawnAtLocation(new net.minecraft.world.item.ItemStack(ModItems.RAW_DINO_MEAT.get(), meat));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.TREX_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.TREX_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.TREX_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.TREX_STEP.get(), 1.0F, 1.0F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 5, this::predicate)
                .triggerableAnim("attack", ATTACK)
                .triggerableAnim("roar", ROAR));
    }

    private PlayState predicate(AnimationState<TRexEntity> state) {
        if (state.isMoving()) {
            return state.setAndContinue(this.isAggressive() ? RUN : WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    static class RoarGoal extends Goal {
        private final TRexEntity rex;

        RoarGoal(TRexEntity rex) {
            this.rex = rex;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = this.rex.getTarget();
            return target != null
                    && this.rex.canRoar()
                    && this.rex.distanceToSqr(target) < 14.0D * 14.0D
                    && this.rex.getRandom().nextInt(40) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return this.rex.isRoaring();
        }

        @Override
        public void start() {
            this.rex.getNavigation().stop();
            this.rex.roar();
        }
    }
}
