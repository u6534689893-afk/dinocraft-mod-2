package com.dinocraft.entity.vehicle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class GyrosphereEntity extends Entity {
    public GyrosphereEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.setMaxUpStep(1.1F);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // Pancerne szkło Kuli Żyroskopowej — chroni przed dinozaurami!
        if (source.getEntity() instanceof Player player && player.isCreative()) {
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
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
            moveFunction.accept(passenger, this.getX(), this.getY() + 0.45D, this.getZ());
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
            // W Kuli Żyroskopowej gracz jest całkowicie bezpieczny i niewidoczny jako cel dla dinozaurów!
            player.setInvulnerable(true);
            this.setYRot(player.getYRot());
            this.yRotO = this.getYRot();

            float forward = player.zza;
            if (forward != 0.0F) {
                float speed = forward > 0 ? 0.38F : -0.20F;
                float rad = this.getYRot() * ((float) Math.PI / 180F);
                this.setDeltaMovement(-Mth.sin(rad) * speed, this.getDeltaMovement().y, Mth.cos(rad) * speed);
            } else {
                this.setDeltaMovement(this.getDeltaMovement().x * 0.8D, this.getDeltaMovement().y, this.getDeltaMovement().z * 0.8D);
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
