package com.dinocraft.client.model;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.TRexEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TRexModel extends DinoGeoModel<TRexEntity> {
    @Override
    public ResourceLocation getModelResource(TRexEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "geo/trex.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(TRexEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "textures/entity/trex.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TRexEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "animations/trex.animation.json");
    }
}
