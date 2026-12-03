package com.dinocraft.events;

import com.dinocraft.client.gui.GyrosphereDashboardScreen;
import com.dinocraft.client.gui.JeepDashboardScreen;
import com.dinocraft.entity.vehicle.GyrosphereEntity;
import com.dinocraft.entity.vehicle.JpJeepEntity;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraft.world.entity.Entity;
import java.util.UUID;
import com.dinocraft.item.RedFlareItem;
import com.dinocraft.network.DinoSyncPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import com.dinocraft.entity.DinoBiology;
import com.dinocraft.entity.DinoNeedsGoal;
import com.dinocraft.registry.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DinoNeedsEvents {
    private static final Map<LivingEntity, Integer> HAND_EAT_TIMERS = new WeakHashMap<>();

    @SubscribeEvent
    public static void onDinoTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
                        int sleep = entity.getPersistentData().getInt("SleepTicks");
        if (sleep > 0) {
            entity.getPersistentData().putInt("SleepTicks", sleep - 1);
            if (!entity.getPersistentData().contains("FrozenYaw")) {
                entity.getPersistentData().putFloat("FrozenYaw", entity.getYRot());
            }
            float frozenYaw = entity.getPersistentData().getFloat("FrozenYaw");
            entity.setYRot(frozenYaw);
            entity.yRotO = frozenYaw;
            if (entity instanceof PathfinderMob mob) {
                mob.yBodyRot = frozenYaw;
                mob.yBodyRotO = frozenYaw;
                mob.yHeadRot = frozenYaw;
                mob.yHeadRotO = frozenYaw;
                mob.setTarget(null);
                mob.setLastHurtByMob(null);
                mob.getNavigation().stop();
                mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
            }
            return;
        } else if (entity.getPersistentData().contains("FrozenYaw")) {
            entity.getPersistentData().remove("FrozenYaw");
        }

        if (!entity.level().isClientSide && entity instanceof PathfinderMob dino && dino.getPersistentData().hasUUID("SurroundTargetUUID")) {
            UUID targetId = dino.getPersistentData().getUUID("SurroundTargetUUID");
            Entity victim = ((ServerLevel) dino.level()).getEntity(targetId);
            if (victim != null && victim.isAlive()) {
                dino.setTarget(null);
                int idx = dino.getPersistentData().getInt("SurroundAngleIdx");
                int total = Math.max(1, dino.getPersistentData().getInt("SurroundTotal"));
                double orbitAngle = ((2.0D * Math.PI * idx) / total) + (dino.tickCount * 0.03D);
                double rx = victim.getX() + Math.cos(orbitAngle) * 4.5D;
                double rz = victim.getZ() + Math.sin(orbitAngle) * 4.5D;
                dino.getNavigation().moveTo(rx, victim.getY(), rz, 1.35D);
                dino.getLookControl().setLookAt(victim, 30.0F, 30.0F);
            } else {
                dino.getPersistentData().remove("SurroundTargetUUID");
            }
        }

        if (!entity.level().isClientSide && entity instanceof DinoNeedsGoal.DinoNeedsHandler handler) {
        if (entity instanceof PathfinderMob dino) {
                String species = dino.getType().getDescription().getString();
                float adultW = species.contains("Brachio") ? 45000.0F : (species.contains("Rex") || species.contains("Indominus") ? 7500.0F : 350.0F);
                DinoBiology.initIfNeeded(dino, species, 10.0F, adultW);
                boolean eating = HAND_EAT_TIMERS.containsKey(dino);
                DinoBiology.tickBiology(dino, eating, false);
            }

            Integer ticks = HAND_EAT_TIMERS.get(entity);
            if (ticks != null) {
                if (ticks > 1) {
                    HAND_EAT_TIMERS.put(entity, ticks - 1);
                } else {
                    HAND_EAT_TIMERS.remove(entity);
                    handler.setEating(false);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDinoFeed(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof PathfinderMob dino)) return;
        if (!(dino instanceof DinoNeedsGoal.DinoNeedsHandler handler)) return;

        ItemStack stack = event.getItemStack();
        Set<Item> foods = Set.of(
                Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON,
                ModItems.RAW_DINO_MEAT.get(), Items.APPLE, Items.WHEAT,
                Items.CARROT, Items.MELON_SLICE, Items.HAY_BLOCK
        );

        if (foods.contains(stack.getItem())) {
            Player player = event.getEntity();
            Vec3 eyeHit = player.getEyePosition().add(player.getLookAngle().scale(player.distanceTo(dino)));

            // Wymaga trafienia bezpośrednio w pysk dinozaura
            if (!DinoNeedsGoal.isClickingMouth(dino, eyeHit, 2.2D, 2.2D, 1.5D)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.PASS);
                return;
            }

            if (!dino.level().isClientSide) {
                HAND_EAT_TIMERS.put(dino, 30);
                handler.setEating(true);
                dino.heal(15.0F);
                dino.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.85F);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(dino.level().isClientSide));
        }
    }
        @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel serverLevel) {
            RedFlareItem.tickActiveFlares(serverLevel);
         @SubscribeEvent
    public static void onRightClickEmptyInVehicle(PlayerInteractEvent.RightClickEmpty event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            if (player.getVehicle() instanceof JpJeepEntity jeep) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        Minecraft.getInstance().setScreen(new JeepDashboardScreen(jeep))
                );
            } else if (player.getVehicle() instanceof GyrosphereEntity gyro) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        Minecraft.getInstance().setScreen(new GyrosphereDashboardScreen(gyro))
                );
            }
        }
    }
        }
    }
}
