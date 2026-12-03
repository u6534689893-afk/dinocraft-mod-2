package com.dinocraft.item;

import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public class LaserPointerItem extends Item {
    private static final DustParticleOptions LASER_DOT = new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.4F);

    public LaserPointerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 maxEnd = eye.add(look.scale(48.0D));

            BlockHitResult hit = level.clip(new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 targetPoint = hit.getLocation();

            // Rysuje wiązkę lasera z dłoni gracza do punktu celowania
            for (int i = 1; i <= 24; i++) {
                Vec3 p = eye.lerp(targetPoint, i / 24.0D);
                serverLevel.sendParticles(LASER_DOT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            serverLevel.sendParticles(LASER_DOT, targetPoint.x, targetPoint.y + 0.1D, targetPoint.z, 8, 0.1D, 0.1D, 0.1D, 0);

            List<PathfinderMob> nearbyDinos = level.getEntitiesOfClass(PathfinderMob.class,
                    new AABB(player.blockPosition()).inflate(48.0D),
                    e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);

            boolean repelMode = player.isShiftKeyDown();
            for (PathfinderMob dino : nearbyDinos) {
                dino.setTarget(null);
                dino.setLastHurtByMob(null);
                dino.getLookControl().setLookAt(targetPoint.x, targetPoint.y, targetPoint.z);
                if (repelMode) {
                    Vec3 away = dino.position().subtract(targetPoint).normalize();
                    Vec3 fleePos = dino.position().add(away.scale(12.0D));
                    dino.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z, 1.4D);
                } else {
                    dino.getNavigation().moveTo(targetPoint.x, targetPoint.y, targetPoint.z, 1.25D);
                                     if (!dino.getPersistentData().hasUUID("OwnerUUID") && dino.getRandom().nextInt(5) == 0) {
                     dino.getPersistentData().putUUID("OwnerUUID", player.getUUID());
                     serverLevel.broadcastEntityEvent(dino, (byte) 7);
                     player.displayClientMessage(Component.literal("§aOswoiłeś dinozaura za pomocą lasera!"), true);
                 }

                }
            }

            level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, repelMode ? 0.6F : 1.8F);
            player.displayClientMessage(Component.literal(repelMode ? "§cLaser: Tryb odstraszania!" : "§aLaser: Przywołano dinozaury do punktu!"), true);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
