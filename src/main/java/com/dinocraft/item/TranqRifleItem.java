package com.dinocraft.item;

import com.dinocraft.entity.DinoBiology;
import com.dinocraft.entity.DinoNeedsGoal;
import com.dinocraft.network.DinoSyncPacket;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class TranqRifleItem extends Item {
    private static final DustParticleOptions DART_TRAIL = new DustParticleOptions(new Vector3f(0.2F, 0.9F, 1.0F), 1.1F);

    public TranqRifleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 end = eye.add(look.scale(40.0D));

            PathfinderMob hitDino = null;
            double bestDist = 40.0D;

            List<PathfinderMob> candidates = level.getEntitiesOfClass(PathfinderMob.class,
                    new AABB(eye, end).inflate(2.0D),
                    e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);

            for (PathfinderMob dino : candidates) {
                Optional<Vec3> hit = dino.getBoundingBox().inflate(0.6D).clip(eye, end);
                if (hit.isPresent()) {
                    double d = eye.distanceTo(hit.get());
                    if (d < bestDist) {
                        bestDist = d;
                        hitDino = dino;
                    }
                }
            }

            Vec3 impactPos = hitDino != null ? hitDino.position().add(0, 1.2D, 0) : end;
            for (int i = 1; i <= 25; i++) {
                Vec3 p = eye.lerp(impactPos, i / 25.0D);
                serverLevel.sendParticles(DART_TRAIL, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }

            level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.2F, 1.6F);
            player.getCooldowns().addCooldown(this, 30);

            if (hitDino != null) {
                hitDino.setTarget(null);
                hitDino.getNavigation().stop();
                hitDino.getPersistentData().putInt("SleepTicks", 600); // 30 sekund snu
                hitDino.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 10, false, false));

                // Natychmiast wysyła stan uśpienia do klienta, żeby model zaczął płynnie opadać!
                DinoSyncPacket.syncToClients(hitDino, DinoBiology.getAgeDays(hitDino), hitDino.getPersistentData().getFloat("AdultWeight"), 600);

                serverLevel.sendParticles(ParticleTypes.NOTE, hitDino.getX(), hitDino.getEyeY() + 0.5D, hitDino.getZ(), 12, 0.4D, 0.4D, 0.4D, 0.1D);
                player.displayClientMessage(Component.literal("§bTrafienie! Dinozaur opada bezwładnie i zasypia na 30 sek.!"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
