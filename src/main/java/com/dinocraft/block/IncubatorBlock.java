package com.dinocraft.block;

import com.dinocraft.entity.DinoBiology;
import com.dinocraft.network.DinoSyncPacket;
import com.dinocraft.registry.ModEntities;
import com.dinocraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public class IncubatorBlock extends Block {
    private static class EggSlot {
        final Item eggItem;
        @Nullable final CompoundTag eggTag;
        int ticksLeft;

        EggSlot(Item eggItem, @Nullable CompoundTag eggTag, int ticksLeft) {
            this.eggItem = eggItem;
            this.eggTag = eggTag;
            this.ticksLeft = ticksLeft;
        }
    }

    private static final Map<BlockPos, EggSlot> INCUBATORS = new HashMap<>();
    private static final int HATCH_TIME_TICKS = 1200; // Dokładnie 1 minuta (60 sekund)

    public IncubatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        BlockPos key = pos.immutable();

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            EggSlot current = INCUBATORS.get(key);

            if (current == null && isDinoEgg(stack.getItem())) {
                CompoundTag copiedTag = stack.hasTag() ? stack.getTag().copy() : null;
                INCUBATORS.put(key, new EggSlot(stack.getItem(), copiedTag, HATCH_TIME_TICKS));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                serverLevel.scheduleTick(key, this, 20);
                level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.4F);
                player.displayClientMessage(Component.literal("§aWłożono jajko do Wylęgarki! Czas wyklucia: §e60 sekund"), true);
                return InteractionResult.SUCCESS;
            }

            if (current != null) {
                int sec = Math.max(1, current.ticksLeft / 20);
                player.displayClientMessage(Component.literal("§eInkubacja w toku... Pozostało: §b" + sec + " sek."), true);
                return InteractionResult.SUCCESS;
            } else {
                player.displayClientMessage(Component.literal("§7Wylęgarka pusta — kliknij PPM jajkiem dinozaura lub hybrydy"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos key = pos.immutable();
        EggSlot slot = INCUBATORS.get(key);
        if (slot == null) return;

        slot.ticksLeft -= 20;
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 4, 0.15D, 0.1D, 0.15D, 0.01D);

        if (slot.ticksLeft > 0) {
            level.scheduleTick(key, this, 20);
        } else {
            INCUBATORS.remove(key);
            EntityType<? extends PathfinderMob> type = getEntityForEgg(slot.eggItem);
            if (type != null) {
                PathfinderMob baby = type.create(level);
                if (baby != null) {
                    baby.moveTo(pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
                    float adultW = 7500.0F;

                    // Jeśli to Jajko Hybrydy — połącz geny i cechy obu rodziców!
                    if (slot.eggTag != null && slot.eggTag.contains("HybridName")) {
                        String hName = slot.eggTag.getString("HybridName");
                        String genes = slot.eggTag.getString("GeneCombo");
                        baby.getPersistentData().putBoolean("IsHybrid", true);
                        baby.getPersistentData().putString("GeneCombo", genes);

                        if (genes.contains("raptor") && baby.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
                            baby.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.40D);
                        }
                        if (genes.contains("brachio") && baby.getAttribute(Attributes.MAX_HEALTH) != null) {
                            baby.getAttribute(Attributes.MAX_HEALTH).setBaseValue(240.0D);
                            baby.setHealth(240.0F);
                            adultW = 28000.0F;
                        }
                        if (genes.contains("triceratops") && baby.getAttribute(Attributes.ARMOR) != null) {
                            baby.getAttribute(Attributes.ARMOR).setBaseValue(14.0D);
                            if (baby.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) {
                                baby.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
                            }
                        }
                        if ((genes.contains("rex") || genes.contains("indominus")) && baby.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                            baby.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(14.0D);
                        }
                        DinoBiology.initIfNeeded(baby, hName, 0.0F, adultW);
                    } else {
                        String species = baby.getType().getDescription().getString();
                        adultW = species.contains("Brachio") ? 45000.0F : (species.contains("Rex") || species.contains("Indominus") ? 7500.0F : 350.0F);
                        DinoBiology.initIfNeeded(baby, species, 0.0F, adultW);
                    }

                    level.addFreshEntity(baby);
                    DinoSyncPacket.syncToClients(baby, 0.0F, adultW);
                }
            }
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 1.5F, 1.0F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D, 25, 0.4D, 0.4D, 0.4D, 0.05D);
        }
    }

    private boolean isDinoEgg(Item item) {
        return getEntityForEgg(item) != null;
    }

    private EntityType<? extends PathfinderMob> getEntityForEgg(Item item) {
        if (item == ModItems.TREX_SPAWN_EGG.get()) return ModEntities.TREX.get();
        if (item == ModItems.BRACHIOSAURUS_SPAWN_EGG.get()) return ModEntities.BRACHIOSAURUS.get();
        if (item == ModItems.TRICERATOPS_SPAWN_EGG.get()) return ModEntities.TRICERATOPS.get();
        if (item == ModItems.VELOCIRAPTOR_SPAWN_EGG.get()) return ModEntities.VELOCIRAPTOR.get();
        if (item == ModItems.UTAHRAPTOR_SPAWN_EGG.get()) return ModEntities.UTAHRAPTOR.get();
        if (item == ModItems.INDOMINUS_REX_SPAWN_EGG.get()) return ModEntities.INDOMINUS_REX.get();
        return null;
    }
}
