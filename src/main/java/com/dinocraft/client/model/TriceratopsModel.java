package com.dinocraft.client.model;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.TriceratopsEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TriceratopsModel extends DinoGeoModel<TriceratopsEntity> {
    @Override
    public ResourceLocation getModelResource(TriceratopsEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "geo/triceratops.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(TriceratopsEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "textures/entity/triceratops.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TriceratopsEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "animations/triceratops.animation.json");
    }
}
