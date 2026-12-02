package com.dinocraft.entity;

import com.dinocraft.registry.ModItems;
import com.dinocraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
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

public class BrachiosaurusEntity extends TamableAnimal implements GeoEntity, DinoNeedsGoal.DinoNeedsHandler {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.brachiosaurus.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.brachiosaurus.walk");
        private static final EntityDataAccessor<Boolean> DRINKING =
            SynchedEntityData.defineId(BrachiosaurusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> EATING =
            SynchedEntityData.defineId(BrachiosaurusEntity.class, EntityDataSerializers.BOOLEAN);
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

    private static final EntityDataAccessor<Boolean> SADDLED =
            SynchedEntityData.defineId(BrachiosaurusEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BrachiosaurusEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return TamableAnimal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 250.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.18D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SADDLED, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Saddled", this.isSaddled());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setSaddled(tag.getBoolean("Saddled"));
    }

    public boolean isSaddled() {
        return this.entityData.get(SADDLED);
    }

    public void setSaddled(boolean saddled) {
        this.entityData.set(SADDLED, saddled);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FollowOwnerGoal(this, 1.0D, 10.0F, 3.0F, false));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.0D, Ingredient.of(Items.HAY_BLOCK), false));
        this.goalSelector.addGoal(4, new EatLeavesGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.goalSelector.addGoal(3, new DinoNeedsGoal(this,
                Set.of(Items.APPLE, Items.WHEAT, Items.CARROT, Items.MELON_SLICE, Items.OAK_LEAVES),
                2.5D, 1.5D));
    }

    public float getMaxUpStep() {
        return 2.0F;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.HAY_BLOCK);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!this.isTame()) {
            if (stack.is(Items.HAY_BLOCK)) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    if (this.random.nextInt(3) == 0) {
                        this.tame(player);
                        this.navigation.stop();
                        this.setTarget(null);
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
            if (stack.is(Items.SADDLE) && !this.isSaddled()) {
                if (!this.level().isClientSide) {
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    this.setSaddled(true);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
            if (this.isSaddled() && !this.isVehicle() && !player.isSecondaryUseActive()) {
                if (!this.level().isClientSide) {
                    player.startRiding(this);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        if (this.getFirstPassenger() instanceof Player player && this.isSaddled()) {
            return player;
        }
        return null;
    }

    @Override
    public double getPassengersRidingOffset() {
        return this.getBbHeight() * 0.8D;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isAlive() && this.isVehicle() && this.getControllingPassenger() instanceof Player rider) {
            this.setYRot(rider.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(rider.getXRot() * 0.5F);
            this.setRot(this.getYRot(), this.getXRot());
            this.yBodyRot = this.getYRot();
            this.yHeadRot = this.getYRot();

            float strafe = rider.xxa * 0.3F;
            float forward = rider.zza;
            if (forward <= 0.0F) {
                forward *= 0.25F;
            }
            this.setSpeed((float) this.getAttributeValue(Attributes.MOVEMENT_SPEED));
            super.travel(new Vec3(strafe, travelVector.y, forward));
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        int meat = 3 + this.random.nextInt(5 + looting);
        this.spawnAtLocation(new ItemStack(ModItems.RAW_DINO_MEAT.get(), meat));
        if (this.isSaddled()) {
            this.spawnAtLocation(new ItemStack(Items.SADDLE));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.BRACHIO_CALL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.BRACHIO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.BRACHIO_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(ModSounds.BRACHIO_STEP.get(), 1.5F, 0.8F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 8, this::predicate));
    }

    private PlayState predicate(AnimationState<BrachiosaurusEntity> state) {
        if (state.isMoving()) {
            return state.setAndContinue(WALK);
        }
        return state.setAndContinue(IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    static class EatLeavesGoal extends Goal {
        private static final int HORIZONTAL_REACH = 4;
        private static final int MIN_HEIGHT = 4;
        private static final int MAX_HEIGHT = 10;

        private final BrachiosaurusEntity dino;
        private BlockPos target;
        private int timer;

        EatLeavesGoal(BrachiosaurusEntity dino) {
            this.dino = dino;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (this.dino.isVehicle() || this.dino.getRandom().nextInt(80) != 0) {
                return false;
            }
            this.target = this.findLeaves();
            return this.target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return this.timer > 0
                    && this.target != null
                    && this.dino.level().getBlockState(this.target).is(BlockTags.LEAVES);
        }

        @Override
        public void start() {
            this.timer = 40;
            this.dino.getNavigation().stop();
        }

        @Override
        public void tick() {
            this.timer--;
            this.dino.getLookControl().setLookAt(
                    this.target.getX() + 0.5D, this.target.getY() + 0.5D, this.target.getZ() + 0.5D);
            if (this.timer == 0 && ForgeEventFactory.getMobGriefingEvent(this.dino.level(), this.dino)) {
                this.dino.level().destroyBlock(this.target, false, this.dino);
                this.dino.heal(5.0F);
            }
        }

        @Override
        public void stop() {
            this.target = null;
            this.timer = 0;
        }

        private BlockPos findLeaves() {
            BlockPos origin = this.dino.blockPosition();
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (int dx = -HORIZONTAL_REACH; dx <= HORIZONTAL_REACH; dx++) {
                for (int dz = -HORIZONTAL_REACH; dz <= HORIZONTAL_REACH; dz++) {
                    for (int dy = MIN_HEIGHT; dy <= MAX_HEIGHT; dy++) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        if (this.dino.level().getBlockState(pos).is(BlockTags.LEAVES)) {
                            double distance = pos.distSqr(origin);
                            if (distance < bestDistance) {
                                bestDistance = distance;
                                best = pos;
                            }
                        }
                    }
                }
            }
            return best;
        }
    }
}
