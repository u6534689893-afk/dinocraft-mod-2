package com.dinocraft.entity.vehicle;

import com.dinocraft.client.gui.GyrosphereDashboardScreen;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class GyrosphereEntity extends Entity {
    private static final EntityDataAccessor<Integer> SPEED_MODE = SynchedEntityData.defineId(GyrosphereEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> LIGHTS_ON = SynchedEntityData.defineId(GyrosphereEntity.class, EntityDataSerializers.BOOLEAN);
    public float wheelSpin = 0.0F;

    public GyrosphereEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.setMaxUpStep(1.25F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(SPEED_MODE, 1); // 0=Wolny, 1=Normalny, 2=Szybki, 3=TURBO
        this.entityData.define(LIGHTS_ON, false);
    }

    public int getSpeedMode() {
        return this.entityData.get(SPEED_MODE);
    }

    public void setSpeedMode(int mode) {
        this.entityData.set(SPEED_MODE, Mth.clamp(mode, 0, 3));
    }

    public boolean areLightsOn() {
        return this.entityData.get(LIGHTS_ON);
    }

    public void toggleLights() {
        this.entityData.set(LIGHTS_ON, !this.areLightsOn());
    }

    public void triggerRepelPulse() {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.NEUTRAL, 1.5F, 1.8F);
            serverLevel.sendParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getY() + 1.5D, this.getZ(), 1, 0, 0, 0, 0);
            List<PathfinderMob> dinos = this.level().getEntitiesOfClass(PathfinderMob.class,
                    this.getBoundingBox().inflate(12.0D), e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);
            for (PathfinderMob dino : dinos) {
                dino.setTarget(null);
                Vec3 push = dino.position().subtract(this.position()).normalize();
                dino.setDeltaMovement(push.x * 1.4D, 0.45D, push.z * 1.4D);
                dino.getNavigation().stop();
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("SpeedMode")) this.setSpeedMode(tag.getInt("SpeedMode"));
        if (tag.contains("LightsOn")) this.entityData.set(LIGHTS_ON, tag.getBoolean("LightsOn"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("SpeedMode", this.getSpeedMode());
        tag.putBoolean("LightsOn", this.areLightsOn());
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
        return false; // 100% pancerna odporność!
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        // Jeśli gracz już siedzi w środku lub klika z Shiftem — otwórz Tablicę Rozdzielczą (GUI)!
        if (player.getVehicle() == this || player.isShiftKeyDown()) {
            if (this.level().isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        Minecraft.getInstance().setScreen(new GyrosphereDashboardScreen(this))
                );
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }

        if (!this.level().isClientSide) {
            boolean mounted = player.startRiding(this);
            if (mounted) {
                player.displayClientMessage(Component.literal("§bWitaj w Kuli Żyroskopowej! Kliknij §eShift + PPM §b(lub PPM na obudowę), aby otworzyć Tablicę Rozdzielczą!"), true);
            }
            return mounted ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 2; // 2 fotele w środku jak na zdjęciu!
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
            float side = idx == 0 ? 0.45F : -0.45F; // Dwa niebieskie fotele obok siebie!
            Vec3 offset = (new Vec3(0.0D, 0.65D, side)).yRot(-this.getYRot() * ((float) Math.PI / 180F) - ((float) Math.PI / 2F));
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
            player.setInvulnerable(true);
            player.fallDistance = 0.0F;
            if (this.areLightsOn()) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 40, 0, false, false));
            }

            this.setYRot(player.getYRot());
            this.yRotO = this.getYRot();

            float[] speeds = {0.22F, 0.42F, 0.75F, 1.25F}; // 4 tryby prędkości aż do MEGA SZYBKIEGO TURBO!
            float maxSpeed = speeds[this.getSpeedMode()];

            float forward = player.zza;
            if (forward != 0.0F) {
                float speed = forward > 0 ? maxSpeed : -0.25F;
                float rad = this.getYRot() * ((float) Math.PI / 180F);
                this.setDeltaMovement(-Mth.sin(rad) * speed, this.getDeltaMovement().y, Mth.cos(rad) * speed);
                this.wheelSpin += speed * 25.0F;

                if (this.level().isClientSide && this.getSpeedMode() >= 2 && this.tickCount % 2 == 0) {
                    this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3D, this.getZ(), 0, 0.03D, 0);
                }
            } else {
                this.setDeltaMovement(this.getDeltaMovement().x * 0.82D, this.getDeltaMovement().y, this.getDeltaMovement().z * 0.82D);
            }
        }
        this.move(MoverType.SELF, this.getDeltaMovement());
    }

    @Override
    protected void removePassenger(Entity passenger) {
        if (passenger instanceof Player player && !player.isCreative()) {
            player.setInvulnerable(false);
        }
        super.removePassenger(passenger);
    }
}
