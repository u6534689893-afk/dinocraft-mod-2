package com.dinocraft.client.model;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.BrachiosaurusEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BrachiosaurusModel extends DinoGeoModel<BrachiosaurusEntity> {
    @Override
    public ResourceLocation getModelResource(BrachiosaurusEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "geo/brachiosaurus.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BrachiosaurusEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "textures/entity/brachiosaurus.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BrachiosaurusEntity animatable) {
        return new ResourceLocation(DinoCraft.MODID, "animations/brachiosaurus.animation.json");
    }
}
