package com.dinocraft.item;

import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public class RedFlareItem extends Item {
    private static final DustParticleOptions FLARE_SMOKE = new DustParticleOptions(new Vector3f(1.0F, 0.08F, 0.08F), 2.2F);

    public RedFlareItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            ItemStack thrownStack = stack.copy();
            thrownStack.setCount(1);
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }

            Vec3 look = player.getLookAngle();
            ItemEntity flareEntity = new ItemEntity(level, player.getX(), player.getEyeY() - 0.2D, player.getZ(), thrownStack);
            flareEntity.setDeltaMovement(look.scale(1.35D).add(0, 0.58D, 0));
            flareEntity.setPickUpDelay(600);
            flareEntity.setGlowingTag(true);
            flareEntity.getPersistentData().putInt("FlareBurnTicks", 600);
            level.addFreshEntity(flareEntity);

            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1.2F, 1.4F);
            player.displayClientMessage(Component.literal("§cOdpalono Czerwoną Flarę! Drapieżniki biegną w jej stronę!"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void tickActiveFlares(ServerLevel level) {
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.ZERO).inflate(48000000.0D),
                e -> e.getPersistentData().contains("FlareBurnTicks"))) {
            int left = item.getPersistentData().getInt("FlareBurnTicks") - 1;
            if (left <= 0) {
                item.discard();
                continue;
            }
            item.getPersistentData().putInt("FlareBurnTicks", left);

            if (left % 2 == 0) {
                level.sendParticles(FLARE_SMOKE, item.getX(), item.getY() + 0.25D, item.getZ(), 4, 0.15D, 0.25D, 0.15D, 0.02D);
                level.sendParticles(ParticleTypes.FLAME, item.getX(), item.getY() + 0.2D, item.getZ(), 2, 0.05D, 0.05D, 0.05D, 0.01D);
            }

            if (left % 10 == 0) {
                List<PathfinderMob> predators = level.getEntitiesOfClass(PathfinderMob.class,
                        item.getBoundingBox().inflate(32.0D),
                        e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);
}

                for (PathfinderMob dino : predators) {
                    if (dino.getPersistentData().getInt("SleepTicks") <= 0) {
                        dino.setTarget(null);
                        dino.getNavigation().moveTo(item.getX(), item.getY(), item.getZ(), 1.35D);
                if (dino.getPersistentData().getInt("SleepTicks") <= 0) {
                        dino.setTarget(null);
                        dino.setLastHurtByMob(null);
                        dino.getNavigation().moveTo(item.getX(), item.getY(), item.getZ(), 1.45D);
}

                    }
                }
            }
        }
    }
}
