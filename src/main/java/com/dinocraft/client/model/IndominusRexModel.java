package com.dinocraft.client.model;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.IndominusRexEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class IndominusRexModel extends DinoGeoModel<IndominusRexEntity> {
    @Override
    public ResourceLocation getModelResource(IndominusRexEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "geo/indominus_rex.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(IndominusRexEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "textures/entity/indominus_rex.png");
    }

    @Override
    public ResourceLocation getAnimationResource(IndominusRexEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "animations/indominus_rex.animation.json");
    }
}
