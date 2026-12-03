package com.dinocraft.block;

import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

public class DinoFeederBlock extends Block {
    public DinoFeederBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, 100);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            feedNearbyDinos(serverLevel, pos);
            player.displayClientMessage(Component.literal("§aPodajnik Przynęty: Nakarmiono dinozaury w klatce!"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        feedNearbyDinos(level, pos);
        level.scheduleTick(pos, this, 200);
    }

    private void feedNearbyDinos(ServerLevel level, BlockPos pos) {
        List<PathfinderMob> dinos = level.getEntitiesOfClass(PathfinderMob.class,
                new AABB(pos).inflate(18.0D),
                e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);

        for (PathfinderMob dino : dinos) {
            float hunger = dino.getPersistentData().getFloat("Hunger");
            if (hunger < 95.0F) {
                dino.getPersistentData().putFloat("Hunger", 100.0F);
                dino.heal(5.0F);
                dino.getNavigation().moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 1.1D);
                level.sendParticles(ParticleTypes.HEART, dino.getX(), dino.getEyeY() + 0.3D, dino.getZ(), 4, 0.3D, 0.3D, 0.3D, 0);
            }
        }
        if (!dinos.isEmpty()) {
            level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.8F, 0.9F);
        }
    }
}
