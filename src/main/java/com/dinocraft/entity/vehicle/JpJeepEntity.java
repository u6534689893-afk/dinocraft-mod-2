package com.dinocraft.entity.vehicle;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class JpJeepEntity extends Entity {
    public JpJeepEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        this.setMaxUpStep(1.1F); // Płynnie podjeżdża pod bloki 1 kratki bez skakania!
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
    public boolean canCollideWith(Entity other) {
        return (other.canBeCollidedWith() || other.isPushable()) && !this.isPassengerOfSameVehicle(other);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            // Shift + PPM = Klakson Jeepa Safari!
            if (!this.level().isClientSide) {
                this.level().playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE.value(), SoundSource.NEUTRAL, 2.0F, 0.7F);
                player.displayClientMessage(Component.literal("§eBEEP! BEEP! (Klakson Jeepa)"), true);
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        if (!this.level().isClientSide) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 2; // Kierowca + Pasażer!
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
            float sideOffset = idx == 0 ? 0.45F : -0.45F; // Kierowca po lewej, pasażer po prawej
            Vec3 offset = (new Vec3(0.0D, 0.55D, sideOffset)).yRot(-this.getYRot() * ((float) Math.PI / 180F) - ((float) Math.PI / 2F));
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
            this.setYRot(player.getYRot());
            this.yRotO = this.getYRot();

            float forward = player.zza; // W / S
            float strafe = player.xxa;  // A / D
            if (Math.abs(strafe) > 0.01F && Math.abs(forward) > 0.01F) {
                this.setYRot(this.getYRot() - strafe * 3.5F);
            }

            if (forward != 0.0F) {
                float speed = forward > 0 ? 0.48F : -0.22F;
                float rad = this.getYRot() * ((float) Math.PI / 180F);
                double vx = -Mth.sin(rad) * speed;
                double vz = Mth.cos(rad) * speed;
                this.setDeltaMovement(vx, this.getDeltaMovement().y, vz);

                if (this.level().isClientSide && this.tickCount % 3 == 0) {
                    this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.3D, this.getZ(), 0, 0.02D, 0);
                }
            } else {
                this.setDeltaMovement(this.getDeltaMovement().x * 0.75D, this.getDeltaMovement().y, this.getDeltaMovement().z * 0.75D);
            }
        } else {
            this.setDeltaMovement(this.getDeltaMovement().x * 0.7D, this.getDeltaMovement().y, this.getDeltaMovement().z * 0.7D);
        }

        this.move(MoverType.SELF, this.getDeltaMovement());
    }
}
