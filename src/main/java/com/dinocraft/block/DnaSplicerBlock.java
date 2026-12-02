package com.dinocraft.block;

import com.dinocraft.item.DnaSyringeItem;
import com.dinocraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.HashMap;
import java.util.Map;

public class DnaSplicerBlock extends Block {
    private static final Map<BlockPos, String> FIRST_SAMPLE = new HashMap<>();

    public DnaSplicerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        BlockPos key = pos.immutable();

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            if (stack.getItem() instanceof DnaSyringeItem && stack.hasTag() && stack.getTag().contains("DinoID")) {
                String dinoName = stack.getTag().getString("DinoID");
                String first = FIRST_SAMPLE.get(key);

                if (first == null) {
                    FIRST_SAMPLE.put(key, dinoName);
                    stack.removeTagKey("TargetUUID");
                    stack.removeTagKey("DinoID");
                    level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.2F);
                    player.displayClientMessage(Component.literal("§bZaładowano 1. próbkę DNA (§e" + dinoName + "§b). Dodaj drugą próbkę innego gatunku!"), true);
                } else {
                    FIRST_SAMPLE.remove(key);
                    stack.removeTagKey("TargetUUID");
                    stack.removeTagKey("DinoID");

                    String g1 = first.split(" #")[0];
                    String g2 = dinoName.split(" #")[0];
                    String hybridName = g1.substring(0, Math.min(5, g1.length())) + g2.toLowerCase();

                    ItemStack hybridEgg;
                    String combo = (g1 + " " + g2).toLowerCase();
                    if (combo.contains("rex") && combo.contains("raptor")) {
                        hybridEgg = new ItemStack(ModItems.INDOMINUS_REX_SPAWN_EGG.get());
                        hybridName = "Indominus Rex";
                    } else if (combo.contains("brachio")) {
                        hybridEgg = new ItemStack(ModItems.BRACHIOSAURUS_SPAWN_EGG.get());
                    } else if (combo.contains("rex") || combo.contains("indominus")) {
                        hybridEgg = new ItemStack(ModItems.TREX_SPAWN_EGG.get());
                    } else if (combo.contains("triceratops")) {
                        hybridEgg = new ItemStack(ModItems.TRICERATOPS_SPAWN_EGG.get());
                    } else {
                        hybridEgg = new ItemStack(ModItems.UTAHRAPTOR_SPAWN_EGG.get());
                    }

                    hybridEgg.getOrCreateTag().putString("HybridName", hybridName);
                    hybridEgg.getOrCreateTag().putString("GeneCombo", combo);
                    hybridEgg.setHoverName(Component.literal("§dJajko Hybrydy: §e" + hybridName + " §7(" + g1 + " + " + g2 + ")"));

                    player.getInventory().add(hybridEgg);
                    level.playSound(null, pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 1.0F, 1.2F);
                    serverLevel.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 25, 0.3D, 0.3D, 0.3D, 0.05D);
                    player.displayClientMessage(Component.literal("§dStworzono Hybrydę §e" + hybridName + "§d! Włóż jajko na 60 sek. do Wylęgarki!"), true);
                }
                return InteractionResult.SUCCESS;
            } else {
                String waiting = FIRST_SAMPLE.get(key);
                if (waiting != null) {
                    player.displayClientMessage(Component.literal("§7W maszynie czeka próbka: §e" + waiting + "§7. Kliknij drugą pełną Strzykawką DNA!"), true);
                } else {
                    player.displayClientMessage(Component.literal("§7Łącznik DNA — kliknij PPM pełną Strzykawką DNA"), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
