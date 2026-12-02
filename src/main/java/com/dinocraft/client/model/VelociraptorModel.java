package com.dinocraft.client.model;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.VelociraptorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class VelociraptorModel extends DinoGeoModel<VelociraptorEntity> {
    @Override
    public ResourceLocation getModelResource(VelociraptorEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "geo/velociraptor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(VelociraptorEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "textures/entity/velociraptor.png");
    }

    @Override
    public ResourceLocation getAnimationResource(VelociraptorEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "animations/velociraptor.animation.json");
    }
}
