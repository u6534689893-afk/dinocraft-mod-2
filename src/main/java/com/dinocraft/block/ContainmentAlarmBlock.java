package com.dinocraft.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3f;

public class ContainmentAlarmBlock extends Block {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final DustParticleOptions ALARM_GLOW = new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 2.5F);

    public ContainmentAlarmBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean active = !state.getValue(POWERED);
            level.setBlock(pos, state.setValue(POWERED, active), 3);
            if (active) {
                level.scheduleTick(pos, this, 10);
                player.displayClientMessage(Component.literal("§c§lALARM WYŁOMU WŁĄCZONY!"), true);
            } else {
                player.displayClientMessage(Component.literal("§aAlarm wyłączony."), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(POWERED)) return;

        boolean highTone = (level.getGameTime() / 10) % 2 == 0;
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2.5F, highTone ? 1.6F : 1.0F);
        level.sendParticles(ALARM_GLOW, pos.getX() + 0.5D, pos.getY() + 1.1D, pos.getZ() + 0.5D, 10, 0.4D, 0.3D, 0.4D, 0);
        level.scheduleTick(pos, this, 10);
    }
}
