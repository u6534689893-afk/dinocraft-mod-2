package com.dinocraft.block;

import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public class DinoLaserRepellerBlock extends Block {
    private static final DustParticleOptions RED_LASER = new DustParticleOptions(new Vector3f(1.0F, 0.05F, 0.05F), 1.3F);

    public DinoLaserRepellerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, 20);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        AABB scanBox = new AABB(pos).inflate(8.0D);
        List<PathfinderMob> dinos = level.getEntitiesOfClass(PathfinderMob.class, scanBox,
                e -> e instanceof DinoNeedsGoal.DinoNeedsHandler);

        for (PathfinderMob dino : dinos) {
            // Rysuje wiązkę czerwonego lasera od wieżyczki do ziemi przed dinozaurem
            Vec3 start = Vec3.atCenterOf(pos);
            Vec3 end = dino.position().add(0, 1.0D, 0);
            for (int i = 1; i <= 12; i++) {
                double t = i / 12.0D;
                Vec3 p = start.lerp(end, t);
                level.sendParticles(RED_LASER, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }

            // Odstrasza dinozaura w przeciwną stronę
            Vec3 fleeDir = dino.position().subtract(start).normalize();
            Vec3 safePoint = dino.position().add(fleeDir.scale(10.0D));
            dino.setTarget(null);
            dino.getNavigation().moveTo(safePoint.x, safePoint.y, safePoint.z, 1.35D);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.6F, 1.9F);
        }

        level.scheduleTick(pos, this, 20);
    }
}
