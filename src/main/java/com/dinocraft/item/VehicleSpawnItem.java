package com.dinocraft.item;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

public class VehicleSpawnItem extends Item {
    private final Supplier<? extends EntityType<?>> entityType;

    public VehicleSpawnItem(Supplier<? extends EntityType<?>> entityType, Properties properties) {
        super(properties);
        this.entityType = entityType;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            BlockPos pos = context.getClickedPos().above();
            Entity vehicle = this.entityType.get().create(level);
            if (vehicle != null) {
                vehicle.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, context.getHorizontalDirection().toYRot(), 0.0F);
                level.addFreshEntity(vehicle);
                level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
                if (context.getPlayer() != null && !context.getPlayer().getAbilities().instabuild) {
                    context.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
