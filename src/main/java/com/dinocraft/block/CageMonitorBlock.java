package com.dinocraft.block;

import com.dinocraft.client.gui.CageMonitorScreen;
import com.dinocraft.entity.DinoBiology;
import com.dinocraft.item.DnaSyringeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CageMonitorBlock extends Block {
    public static final Map<BlockPos, CompoundTag> MONITOR_DATA = new HashMap<>();

    public CageMonitorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);

        // 1. Kliknięcie pełną strzykawką DNA — podłącza dinozaura do monitora
        if (stack.getItem() instanceof DnaSyringeItem && stack.hasTag() && stack.getTag().contains("TargetUUID")) {
            if (!level.isClientSide) {
                CompoundTag saved = stack.getTag().copy();
                MONITOR_DATA.put(pos.immutable(), saved);
                level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0F, 1.3F);
                player.displayClientMessage(Component.literal("§aMonitor połączony z: §e" + saved.getString("DinoID")), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // 2. Kliknięcie pustą ręką — pobiera aktualne dane i otwiera ekran monitora
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            CompoundTag data = MONITOR_DATA.get(pos.immutable());
            if (data != null && data.hasUUID("TargetUUID")) {
                UUID uuid = data.getUUID("TargetUUID");
                Entity target = serverLevel.getEntity(uuid);
                if (target instanceof PathfinderMob dino && dino.isAlive()) {
                    data.putFloat("AgeDays", DinoBiology.getAgeDays(dino));
                    data.putFloat("WeightKg", DinoBiology.getCurrentWeightKg(dino));
                    data.putFloat("Hunger", DinoBiology.getHunger(dino));
                    data.putFloat("Health", Math.round(dino.getHealth()));
                    data.putFloat("MaxHealth", Math.round(dino.getMaxHealth()));
                    data.putInt("PosX", dino.blockPosition().getX());
                    data.putInt("PosY", dino.blockPosition().getY());
                    data.putInt("PosZ", dino.blockPosition().getZ());
                    data.putString("Status", dino.getTarget() != null ? "§cAGRESYWNY / POLUJE" : "§aSPOKOJNY");
                } else {
                    data.putString("Status", "§8POZA ZASIĘGIEM / BRAK SYGNAŁU");
                }
            }
        } else if (level.isClientSide) {
            CompoundTag clientTag = MONITOR_DATA.get(pos.immutable());
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    Minecraft.getInstance().setScreen(new CageMonitorScreen(pos, clientTag))
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
