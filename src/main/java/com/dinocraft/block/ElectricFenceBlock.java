package com.dinocraft.block;

import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ElectricFenceBlock extends IronBarsBlock {
    public ElectricFenceBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Wysoka na 1.5 bloku bariera fizyczna, której dinozaur nie przeskoczy
        return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 1.5D, 1.0D);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity instanceof PathfinderMob dino && entity instanceof DinoNeedsGoal.DinoNeedsHandler) {
            if (dino.tickCount % 15 == 0) {
                dino.hurt(level.damageSources().lightningBolt(), 2.0F);
                dino.setTarget(null);

                // Odrzuca dinozaura w głąb klatki (od ogrodzenia)
                Vec3 away = dino.position().subtract(Vec3.atCenterOf(pos)).normalize();
                dino.setDeltaMovement(away.x * 0.65D, 0.25D, away.z * 0.65D);
                dino.getNavigation().stop();

                level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.7F, 1.8F);
                if (level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, 18, 0.3D, 0.4D, 0.3D, 0.1D);
                }
            }
        }
        super.entityInside(state, level, pos, entity);
    }
}
