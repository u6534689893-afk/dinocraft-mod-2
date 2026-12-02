package com.dinocraft.client.render;

import com.dinocraft.client.model.UtahraptorModel;
import com.dinocraft.entity.UtahraptorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class UtahraptorRenderer extends GeoEntityRenderer<UtahraptorEntity> {
    public UtahraptorRenderer(EntityRendererProvider.Context context) {
        super(context, new UtahraptorModel());
        this.shadowRadius = 0.8F;
    }
}
