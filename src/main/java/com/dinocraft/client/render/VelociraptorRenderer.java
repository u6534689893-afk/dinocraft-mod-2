package com.dinocraft.client.render;

import com.dinocraft.client.model.VelociraptorModel;
import com.dinocraft.entity.VelociraptorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class VelociraptorRenderer extends GeoEntityRenderer<VelociraptorEntity> {
    public VelociraptorRenderer(EntityRendererProvider.Context context) {
        super(context, new VelociraptorModel());
        this.shadowRadius = 0.5F;
    }
}
