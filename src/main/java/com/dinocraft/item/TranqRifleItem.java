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
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;

public class TranqRifleItem extends Item {
    private static final DustParticleOptions DART_TRAIL = new DustParticleOptions(new Vector3f(0.15F, 0.85F, 1.0F), 1.0F);

    public TranqRifleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 end = eye.add(look.scale(45.0D));

            PathfinderMob hitDino = null;
            double bestDist = 45.0D;

            List<PathfinderMob> candidates = level.getEntitiesOfClass(PathfinderMob.class,
                    new AABB(eye, end).inflate(2.5D),
                    e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);

            for (PathfinderMob dino : candidates) {
                Optional<Vec3> hit = dino.getBoundingBox().inflate(0.7D).clip(eye, end);
                if (hit.isPresent()) {
                    double d = eye.distanceTo(hit.get());
                    if (d < bestDist) {
                        bestDist = d;
                        hitDino = dino;
                    }
                }
            }

            Vec3 impactPos = hitDino != null ? hitDino.position().add(0, hitDino.getBbHeight() * 0.55D, 0) : end;
            for (int i = 1; i <= 25; i++) {
                Vec3 p = eye.lerp(impactPos, i / 25.0D);
                serverLevel.sendParticles(DART_TRAIL, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }

            level.playSound(null, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.2F, 1.6F);
            player.getCooldowns().addCooldown(this, 20);

            if (hitDino != null) {
                // Wbija widoczną strzałkę w ciało dinozaura!
                Arrow dart = new Arrow(level, impactPos.x - look.x * 0.3D, impactPos.y - look.y * 0.3D, impactPos.z - look.z * 0.3D);
                dart.setOwner(player);
                dart.setBaseDamage(0.0D);
                dart.setSilent(true);
                dart.setDeltaMovement(look.scale(1.5D));
                level.addFreshEntity(dart);
                hitDino.setArrowCount(hitDino.getArrowCount() + 1);

                // Uśpienie na 20 sekund (400 ticków) z pełną blokadą ruchu i obracania
                hitDino.setTarget(null);
                hitDino.setLastHurtByMob(null);
                hitDino.getNavigation().stop();
                hitDino.setDeltaMovement(Vec3.ZERO);
                hitDino.getPersistentData().putInt("SleepTicks", 400);

                DinoSyncPacket.syncToClients(hitDino, DinoBiology.getAgeDays(hitDino), hitDino.getPersistentData().getFloat("AdultWeight"), 400);

                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, impactPos.x, impactPos.y, impactPos.z, 14, 0.3D, 0.3D, 0.3D, 0.05D);
                player.displayClientMessage(Component.literal("§bTrafienie strzałką! Dinozaur opada i zasypia na 20 sek.!"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
