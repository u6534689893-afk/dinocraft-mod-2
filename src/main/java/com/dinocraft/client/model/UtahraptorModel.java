package com.dinocraft.client.model;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.UtahraptorEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class UtahraptorModel extends DinoGeoModel<UtahraptorEntity> {
    @Override
    public ResourceLocation getModelResource(UtahraptorEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "geo/utahraptor.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(UtahraptorEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "textures/entity/utahraptor.png");
    }

    @Override
    public ResourceLocation getAnimationResource(UtahraptorEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "animations/utahraptor.animation.json");
    }
}
