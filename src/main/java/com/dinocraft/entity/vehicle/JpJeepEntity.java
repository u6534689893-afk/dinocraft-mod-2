package com.dinocraft.entity.vehicle;

import com.dinocraft.client.gui.JeepDashboardScreen;
import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class JpJeepEntity extends Entity {
    private static final EntityDataAccessor<Integer> GEAR_MODE = SynchedEntityData.defineId(JpJeepEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HEADLIGHTS = SynchedEntityData.defineId(JpJeepEntity.class, EntityDataSerializers.BOOLEAN);
    public float wheelRotation = 0.0F;

    public JpJeepEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.setMaxUpStep(1.25F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(GEAR_MODE, 1);
        this.entityData.define(HEADLIGHTS, false);
    }

    public int getGearMode() {
        return this.entityData.get(GEAR_MODE);
    }

    public void setGearMode(int gear) {
        this.entityData.set(GEAR_MODE, Mth.clamp(gear, 0, 3));
    }

    public boolean areHeadlightsOn() {
        return this.entityData.get(HEADLIGHTS);
    }

    public void toggleHeadlights() {
        this.entityData.set(HEADLIGHTS, !this.areHeadlightsOn());
    }

    public void honkAndScare() {
        if (!this.level().isClientSide) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.NEUTRAL, 2.2F, 0.65F);
            List<PathfinderMob> dinos = this.level().getEntitiesOfClass(PathfinderMob.class,
                    this.getBoundingBox().inflate(14.0D), e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);
            for (PathfinderMob dino : dinos) {
                if (dino.getBbHeight() < 2.6F) {
                    dino.setTarget(null);
                    Vec3 away = dino.position().subtract(this.position()).normalize();
                    Vec3 flee = dino.position().add(away.scale(10.0D));
                    dino.getNavigation().moveTo(flee.x, flee.y, flee.z, 1.45D);
                }
            }
        }
    }

    public void activateNitroBoost() {
        if (!this.level().isClientSide) {
            float rad = this.getYRot() * ((float) Math.PI / 180F);
            this.setDeltaMovement(-Mth.sin(rad) * 1.65D, 0.15D, Mth.cos(rad) * 1.65D);
            this.level().playSound(null, this.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.NEUTRAL, 1.5F, 0.8F);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.4D, this.getZ(), 20, 0.3D, 0.2D, 0.3D, 0.05D);
            }
        }
    }
       @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("GearMode")) this.setGearMode(tag.getInt("GearMode"));
        if (tag.contains("Headlights")) this.entityData.set(HEADLIGHTS, tag.getBoolean("Headlights"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("GearMode", this.getGearMode());
        tag.putBoolean("Headlights", this.areHeadlightsOn());
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && player.isCreative() && player.isShiftKeyDown()) {
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.getVehicle() == this || player.isShiftKeyDown()) {
            if (this.level().isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        Minecraft.getInstance().setScreen(new JeepDashboardScreen(this))
                );
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (!this.level().isClientSide) {
            boolean mounted = player.startRiding(this);
            if (mounted) {
                player.displayClientMessage(Component.literal("§eJeep Wrangler #18! Kliknij §aShift + PPM§e, aby otworzyć Panel Kierowcy!"), true);
            }
            return mounted ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 2;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = this.getFirstPassenger();
        return first instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        if (this.hasPassenger(passenger)) {
            int idx = this.getPassengers().indexOf(passenger);
            float sideOffset = idx == 0 ? 0.42F : -0.42F;
            Vec3 offset = (new Vec3(-0.15D, 0.58D, sideOffset)).yRot(-this.getYRot() * ((float) Math.PI / 180F) - ((float) Math.PI / 2F));
            moveFunction.accept(passenger, this.getX() + offset.x, this.getY() + offset.y, this.getZ() + offset.z);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isNoGravity()) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.06D, 0.0D));
        }

        LivingEntity driver = this.getControllingPassenger();
        if (driver instanceof Player player) {
            player.fallDistance = 0.0F;
            if (this.areHeadlightsOn()) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 40, 0, false, false));
            }

            this.setYRot(player.getYRot());
            this.yRotO = this.getYRot();

            float[] speeds = {0.25F, 0.48F, 0.78F, 1.18F};
            float maxSpeed = speeds[this.getGearMode()];

            float forward = player.zza;
            if (forward != 0.0F) {
                float speed = forward > 0 ? maxSpeed : -0.25F;
                float rad = this.getYRot() * ((float) Math.PI / 180F);
                this.setDeltaMovement(-Mth.sin(rad) * speed, this.getDeltaMovement().y, Mth.cos(rad) * speed);
                this.wheelRotation += speed * 30.0F;

                if (this.level().isClientSide && this.tickCount % 2 == 0) {
                    this.level().addParticle(this.getGearMode() == 3 ? ParticleTypes.FLAME : ParticleTypes.SMOKE,
                            this.getX(), this.getY() + 0.35D, this.getZ(), 0, 0.02D, 0);
                }
            } else {
                this.setDeltaMovement(this.getDeltaMovement().x * 0.78D, this.getDeltaMovement().y, this.getDeltaMovement().z * 0.78D);
            }
        } else {
            this.setDeltaMovement(this.getDeltaMovement().x * 0.75D, this.getDeltaMovement().y, this.getDeltaMovement().z * 0.75D);
        }

        this.move(MoverType.SELF, this.getDeltaMovement());
    }
}
