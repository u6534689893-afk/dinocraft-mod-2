package com.dinocraft.item;

import com.dinocraft.entity.DinoBiology;
import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class LaserPointerItem extends Item {
    private static final DustParticleOptions BEAM_RED = new DustParticleOptions(new Vector3f(1.0F, 0.05F, 0.05F), 1.4F);
    private static final DustParticleOptions BEAM_GREEN = new DustParticleOptions(new Vector3f(0.1F, 1.0F, 0.2F), 1.5F);
    private static final DustParticleOptions BEAM_BLUE = new DustParticleOptions(new Vector3f(0.15F, 0.6F, 1.0F), 1.4F);
    private static final DustParticleOptions BEAM_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.1F), 1.4F);

    public LaserPointerItem(Properties properties) {
        super(properties);
    }

        @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof PathfinderMob dino && target instanceof DinoNeedsGoal.DinoNeedsHandler) {
            if (!player.level().isClientSide) {
                String dinoName = DinoBiology.getDinoID(dino);
                if (dinoName.isEmpty()) dinoName = dino.getName().getString();
                int train = dino.getPersistentData().getInt("TrainingLevel");

                // Zwykły PPM (bez Shift) = Sprawdź aktualny poziom wyszkolenia!
                if (!player.isShiftKeyDown()) {
                    String rank = train >= 100 ? "§6ALFA (100%)" : (train >= 50 ? "§aWyszkolony (" + train + "%)" : "§ePoczątkujący (" + train + "%)");
                    player.displayClientMessage(Component.literal("§7Dinozaur: §f" + dinoName + " §7| Trening: " + rank), true);
                    return InteractionResult.SUCCESS;
                }

                // Shift + PPM = Sparuj lub odłącz od lasera
                CompoundTag tag = stack.getOrCreateTag();
                ListTag list = tag.getList("LinkedDinos", Tag.TAG_STRING);
                String uuidStr = dino.getUUID().toString();

                int foundIdx = -1;
                for (int i = 0; i < list.size(); i++) {
                    if (list.getString(i).equals(uuidStr)) {
                        foundIdx = i;
                        break;
                    }
                }

                if (foundIdx >= 0) {
                    list.remove(foundIdx);
                    tag.put("LinkedDinos", list);
                    player.displayClientMessage(Component.literal("§cOdłączono od lasera: §e" + dinoName), true);
                } else {
                    list.add(StringTag.valueOf(uuidStr));
                    tag.put("LinkedDinos", list);
                    dino.getPersistentData().putUUID("OwnerUUID", player.getUUID());
                    train = Math.min(100, train + 15);
                    dino.getPersistentData().putInt("TrainingLevel", train);
                    player.level().broadcastEntityEvent(dino, (byte) 7);
                    player.displayClientMessage(Component.literal("§aSparowano z laserem: §e" + dinoName + " §7(Trening: " + train + "%)"), true);
                }
                player.setItemInHand(hand, stack);
                player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.5F);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            CompoundTag tag = stack.getOrCreateTag();
            int mode = tag.getInt("LaserMode");

            if (player.isShiftKeyDown()) {
                mode = (mode + 1) % 4;
                tag.putInt("LaserMode", mode);
                String[] names = {
                        "§cTRYB CZERWONY: Okrążenie Ofiary",
                        "§aTRYB ZIELONY: Egzekucja i Skok na Cel!",
                        "§bTRYB NIEBIESKI: Pozycja Zasadzki",
                        "§eTRYB ZŁOTY: Natychmiastowy Powrót"
                };
                level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.9F, 1.4F);
                player.displayClientMessage(Component.literal(names[mode]), true);
                return InteractionResultHolder.success(stack);
            }

            List<PathfinderMob> linked = getLinkedDinos(serverLevel, tag);
            if (linked.isEmpty()) {
                player.displayClientMessage(Component.literal("§cBrak podłączonych dinozaurów! Kliknij Shift + PPM na dinozaura, aby go sparować."), true);
                return InteractionResultHolder.fail(stack);
            }
                        if (mode == 3) {
                for (PathfinderMob dino : linked) {
                    dino.setTarget(null);
                    dino.setLastHurtByMob(null);
                    dino.getPersistentData().remove("SurroundTargetUUID");
                    dino.getNavigation().moveTo(player, 1.4D);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
                player.displayClientMessage(Component.literal("§eWezwano podłączone dinozaury (" + linked.size() + ") z powrotem!"), true);
                return InteractionResultHolder.success(stack);
            }

            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 maxEnd = eye.add(look.scale(55.0D));

            LivingEntity targetVictim = null;
            double bestDist = 55.0D;
            for (LivingEntity cand : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, maxEnd).inflate(2.0D),
                    e -> e != player && e.isAlive() && !linked.contains(e))) {
                Optional<Vec3> hit = cand.getBoundingBox().inflate(0.5D).clip(eye, maxEnd);
                if (hit.isPresent() && eye.distanceTo(hit.get()) < bestDist) {
                    bestDist = eye.distanceTo(hit.get());
                    targetVictim = cand;
                }
            }

            BlockHitResult blockHit = level.clip(new ClipContext(eye, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 hitPoint = targetVictim != null ? targetVictim.position().add(0, targetVictim.getBbHeight() * 0.5D, 0) : blockHit.getLocation();

            DustParticleOptions beam = mode == 0 ? BEAM_RED : (mode == 1 ? BEAM_GREEN : BEAM_BLUE);
            for (int i = 1; i <= 30; i++) {
                Vec3 p = eye.lerp(hitPoint, i / 30.0D);
                serverLevel.sendParticles(beam, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            serverLevel.sendParticles(beam, hitPoint.x, hitPoint.y + 0.1D, hitPoint.z, 10, 0.15D, 0.15D, 0.15D, 0);

            for (int idx = 0; idx < linked.size(); idx++) {
                PathfinderMob dino = linked.get(idx);
                if (dino.getPersistentData().getInt("SleepTicks") > 0) continue;

                int train = Math.min(100, dino.getPersistentData().getInt("TrainingLevel") + 5);
                dino.getPersistentData().putInt("TrainingLevel", train);

                if (mode == 0 && targetVictim != null) {
                    dino.setTarget(null);
                    dino.setLastHurtByMob(null);
                    dino.getPersistentData().putUUID("SurroundTargetUUID", targetVictim.getUUID());
                    dino.getPersistentData().putInt("SurroundAngleIdx", idx);
                    dino.getPersistentData().putInt("SurroundTotal", linked.size());

                    double angle = (2.0D * Math.PI * idx) / Math.max(1, linked.size());
                    double rx = targetVictim.getX() + Math.cos(angle) * 4.5D;
                    double rz = targetVictim.getZ() + Math.sin(angle) * 4.5D;
                    dino.getNavigation().moveTo(rx, targetVictim.getY(), rz, 1.45D);
                    dino.getLookControl().setLookAt(targetVictim, 30.0F, 30.0F);
                } else if (mode == 1 && targetVictim != null) {
                    dino.getPersistentData().remove("SurroundTargetUUID");
                    dino.setTarget(targetVictim);
                    dino.getNavigation().moveTo(targetVictim, 1.55D);

                    Vec3 jumpVec = targetVictim.position().subtract(dino.position()).normalize();
                    dino.setDeltaMovement(jumpVec.x * 0.95D, 0.55D, jumpVec.z * 0.95D);
                    serverLevel.sendParticles(ParticleTypes.CRIT, dino.getX(), dino.getY() + 0.5D, dino.getZ(), 12, 0.3D, 0.3D, 0.3D, 0.1D);
                } else if (mode == 2) {
                    dino.getPersistentData().remove("SurroundTargetUUID");
                    dino.setTarget(null);
                    dino.getNavigation().moveTo(hitPoint.x, hitPoint.y, hitPoint.z, 1.35D);
                }
            }

            if (mode == 0) {
                level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.7F);
                player.displayClientMessage(Component.literal(targetVictim != null
                        ? "§cWataha okrąża cel: §e" + targetVictim.getName().getString() + " §7(Zmień na Zielony, aby zaatakować!)"
                        : "§cWskaż czerwonym laserem ofiarę, aby ją okrążyć!"), true);
            } else if (mode == 1) {
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.9F, 1.4F);
                player.displayClientMessage(Component.literal(targetVictim != null
                        ? "§a§lATAK! Dinozaury skaczą na cel!"
                        : "§aWskaż zielonym laserem cel do ataku!"), true);
            } else if (mode == 2) {
                level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.1F);
                player.displayClientMessage(Component.literal("§bUstawiono zasadzkę w punkcie lasera!"), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private List<PathfinderMob> getLinkedDinos(ServerLevel level, CompoundTag tag) {
        List<PathfinderMob> result = new ArrayList<>();
        if (!tag.contains("LinkedDinos")) return result;
        ListTag list = tag.getList("LinkedDinos", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            try {
                UUID id = UUID.fromString(list.getString(i));
                Entity e = level.getEntity(id);
                if (e instanceof PathfinderMob dino && dino.isAlive()) {
                    result.add(dino);
                }
            } catch (Exception ignored) {
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getOrCreateTag();
        int count = tag.contains("LinkedDinos") ? tag.getList("LinkedDinos", Tag.TAG_STRING).size() : 0;
        int mode = tag.getInt("LaserMode");
        String[] modeLabels = {"§cCzerwony (Okrążanie)", "§aZielony (Atak i Skok)", "§bNiebieski (Zasadzka)", "§eZłoty (Powrót)"};
        tooltip.add(Component.literal("§7Aktywny tryb: " + modeLabels[mode]));
        tooltip.add(Component.literal("§7Sparowane dinozaury: §f" + count));
        tooltip.add(Component.literal("§8Shift + PPM na dinozaura: Sparuj/Odłącz"));
        tooltip.add(Component.literal("§8Shift + PPM w powietrze: Zmień kolor lasera"));
    }
}

