package com.dinocraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class DinoNeedsGoal extends Goal {
    public interface DinoNeedsHandler {
        void setDrinking(boolean drinking);
        void setEating(boolean eating);
        boolean isBusyWithAction();
    }

    private final PathfinderMob dino;
    private final DinoNeedsHandler handler;
    private final Set<Item> acceptedFoods;
    private final double mouthReach;
    private final double mouthHeight;

    private BlockPos targetWaterPos;
    private ItemEntity targetFoodItem;
    private int actionTicks = 0;
    private int cooldown = 100;

    public DinoNeedsGoal(PathfinderMob dino, Set<Item> acceptedFoods, double mouthReach, double mouthHeight) {
        this.dino = dino;
        this.handler = (DinoNeedsHandler) dino;
        this.acceptedFoods = acceptedFoods;
        this.mouthReach = mouthReach;
        this.mouthHeight = mouthHeight;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.handler.isBusyWithAction()) return false;
        if (this.cooldown > 0) {
            this.cooldown--;
            return false;
        }

        // 1. Najpierw szukaj jedzenia leżącego na ziemi w promieniu 12 kratek
        List<ItemEntity> items = this.dino.level().getEntitiesOfClass(
                ItemEntity.class,
                this.dino.getBoundingBox().inflate(12.0D, 4.0D, 12.0D),
                item -> item.isAlive() && !item.hasPickUpDelay() && this.acceptedFoods.contains(item.getItem().getItem())
        );
        if (!items.isEmpty()) {
            this.targetFoodItem = items.get(0);
            this.targetWaterPos = null;
            return true;
        }

        // 2. Jeśli nie ma jedzenia, raz na jakiś czas poszukaj wody do picia (promień 14 kratek)
        if (this.dino.getRandom().nextInt(40) == 0) {
            BlockPos water = findNearestWaterShore(14);
            if (water != null) {
                this.targetWaterPos = water;
                this.targetFoodItem = null;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.handler.isBusyWithAction()) return false;
        if (this.targetFoodItem != null) {
            return this.targetFoodItem.isAlive() && this.actionTicks < 50;
        }
        if (this.targetWaterPos != null) {
            return this.actionTicks < 70;
        }
        return false;
    }

    @Override
    public void start() {
        this.actionTicks = 0;
    }

    @Override
    public void stop() {
        this.handler.setDrinking(false);
        this.handler.setEating(false);
        this.targetWaterPos = null;
        this.targetFoodItem = null;
        this.actionTicks = 0;
        this.cooldown = 160;
    }

    @Override
    public void tick() {
        if (this.targetFoodItem != null && this.targetFoodItem.isAlive()) {
            Vec3 foodPos = this.targetFoodItem.position();
            this.dino.getLookControl().setLookAt(foodPos.x, foodPos.y, foodPos.z);

            if (this.dino.distanceToSqr(this.targetFoodItem) > (this.mouthReach + 1.2D) * (this.mouthReach + 1.2D)) {
                this.dino.getNavigation().moveTo(this.targetFoodItem, 1.0D);
                this.handler.setEating(false);
            } else {
                this.dino.getNavigation().stop();
                this.handler.setEating(true);
                this.actionTicks++;

                if (this.actionTicks % 10 == 0) {
                    this.dino.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.85F);
                }
                if (this.actionTicks == 35 && this.targetFoodItem.isAlive()) {
                    ItemStack stack = this.targetFoodItem.getItem();
                    if (this.dino.level() instanceof ServerLevel serverLevel) {
                        serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack),
                                foodPos.x, foodPos.y + 0.3D, foodPos.z, 12, 0.2D, 0.2D, 0.2D, 0.05D);
                    }
                    stack.shrink(1);
                    if (stack.isEmpty()) {
                        this.targetFoodItem.discard();
                    }
                    this.dino.heal(15.0F);
                }
            }
        } else if (this.targetWaterPos != null) {
            Vec3 waterCenter = Vec3.atCenterOf(this.targetWaterPos);
            this.dino.getLookControl().setLookAt(waterCenter.x, waterCenter.y, waterCenter.z);

            if (this.dino.distanceToSqr(waterCenter) > (this.mouthReach + 1.5D) * (this.mouthReach + 1.5D)) {
                this.dino.getNavigation().moveTo(waterCenter.x, waterCenter.y, waterCenter.z, 0.9D);
                this.handler.setDrinking(false);
            } else {
                this.dino.getNavigation().stop();
                this.handler.setDrinking(true);
                this.actionTicks++;

                if (this.actionTicks % 15 == 0) {
                    this.dino.playSound(SoundEvents.GENERIC_DRINK, 1.0F, 0.85F);
                }
            }
        }
    }

    private BlockPos findNearestWaterShore(int radius) {
        BlockPos origin = this.dino.blockPosition();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx += 2) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -radius; dz <= radius; dz += 2) {
                    BlockPos check = origin.offset(dx, dy, dz);
                    if (this.dino.level().getFluidState(check).is(FluidTags.WATER)
                            && this.dino.level().isEmptyBlock(check.above())) {
                        double d = check.distSqr(origin);
                        if (d < bestDist) {
                            bestDist = d;
                            best = check;
                        }
                    }
                }
            }
        }
        return best;
    }

    // Sprawdza, czy gracz trafił bezpośrednio w pysk dinozaura
    public static boolean isClickingMouth(PathfinderMob dino, Vec3 clickLocation, double forwardOffset, double mouthY, double radius) {
        float yawRad = (float) Math.toRadians(dino.yBodyRot);
        double mouthX = dino.getX() - Math.sin(yawRad) * forwardOffset;
        double mouthZ = dino.getZ() + Math.cos(yawRad) * forwardOffset;
        Vec3 mouthPos = new Vec3(mouthX, dino.getY() + mouthY, mouthZ);
        return clickLocation.distanceTo(mouthPos) <= radius;
    }
}
