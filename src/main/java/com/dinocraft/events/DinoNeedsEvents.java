package com.dinocraft.events;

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
        if (!entity.level().isClientSide && entity instanceof DinoNeedsGoal.DinoNeedsHandler handler) {
        if (entity instanceof PathfinderMob dino) {
                String species = dino.getType().getDescription().getString();
                float adultW = species.contains("Brachio") ? 45000.0F : (species.contains("Rex") || species.contains("Indominus") ? 7500.0F : 350.0F);
                DinoBiology.initIfNeeded(dino, species, 10.0F, adultW);
                boolean eating = HAND_EAT_TIMERS.containsKey(dino);
                DinoBiology.tickBiology(dino, eating, false);
                            int sleep = dino.getPersistentData().getInt("SleepTicks");
                if (sleep > 0) {
                    dino.getPersistentData().putInt("SleepTicks", sleep - 1);
                    dino.setTarget(null);
                    dino.getNavigation().stop();
                    if (sleep % 10 == 1) {
                        DinoSyncPacket.syncToClients(dino, DinoBiology.getAgeDays(dino), dino.getPersistentData().getFloat("AdultWeight"), sleep - 1);
                    }
                    return;
                }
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
        }
    }
}
