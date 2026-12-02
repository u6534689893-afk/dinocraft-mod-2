package com.dinocraft.client.render;

import com.dinocraft.client.model.TRexModel;
import com.dinocraft.entity.TRexEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TRexRenderer extends GeoEntityRenderer<TRexEntity> {
    public TRexRenderer(EntityRendererProvider.Context context) {
        super(context, new TRexModel());
        this.shadowRadius = 2.0F;
    }
}
