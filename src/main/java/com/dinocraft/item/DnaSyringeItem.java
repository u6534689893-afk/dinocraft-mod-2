package com.dinocraft.item;

import com.dinocraft.entity.DinoBiology;
import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class DnaSyringeItem extends Item {
    public DnaSyringeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof PathfinderMob dino && target instanceof DinoNeedsGoal.DinoNeedsHandler) {
            if (!player.level().isClientSide) {
                String dinoId = DinoBiology.getDinoID(dino);
                if (dinoId.isEmpty()) dinoId = dino.getName().getString();

                CompoundTag tag = stack.getOrCreateTag();
                tag.putUUID("TargetUUID", dino.getUUID());
                tag.putString("DinoID", dinoId);
                tag.putFloat("AgeDays", DinoBiology.getAgeDays(dino));
                tag.putFloat("WeightKg", DinoBiology.getCurrentWeightKg(dino));
                tag.putFloat("Hunger", DinoBiology.getHunger(dino));
                tag.putFloat("Health", Math.round(dino.getHealth()));
                tag.putFloat("MaxHealth", Math.round(dino.getMaxHealth()));

                player.setItemInHand(hand, stack);
                dino.hurt(player.damageSources().playerAttack(player), 0.5F);
                player.playSound(SoundEvents.BOTTLE_FILL, 1.0F, 1.2F);
                player.displayClientMessage(Component.literal("§aPobrano próbkę DNA: §e" + dinoId), true);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains("DinoID");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("DinoID")) {
            CompoundTag tag = stack.getTag();
            tooltip.add(Component.literal("§6Próbka DNA: §f" + tag.getString("DinoID")));
            tooltip.add(Component.literal("§7Wiek: §b" + tag.getFloat("AgeDays") + " dni"));
            tooltip.add(Component.literal("§7Waga: §a" + tag.getFloat("WeightKg") + " kg"));
            tooltip.add(Component.literal("§7Głód: §e" + tag.getFloat("Hunger") + "%"));
            tooltip.add(Component.literal("§8Kliknij PPM na Monitor Klatki, aby podłączyć"));
        } else {
            tooltip.add(Component.literal("§7Pusta strzykawka — kliknij PPM na dinozaura"));
        }
    }
}
