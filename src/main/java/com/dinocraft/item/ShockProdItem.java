package com.dinocraft.item;

import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public class ShockProdItem extends Item {
    public ShockProdItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide && target instanceof PathfinderMob dino && target instanceof DinoNeedsGoal.DinoNeedsHandler) {
            dino.setTarget(null);
            dino.getNavigation().stop();
            Vec3 push = dino.position().subtract(attacker.position()).normalize();
            dino.setDeltaMovement(push.x * 1.1D, 0.35D, push.z * 1.1D);

            target.level().playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.0F, 1.9F);
            if (target.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, dino.getX(), dino.getEyeY(), dino.getZ(), 25, 0.4D, 0.4D, 0.4D, 0.15D);
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
