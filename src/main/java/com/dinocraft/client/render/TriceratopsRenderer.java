package com.dinocraft.client.render;

import com.dinocraft.client.model.TriceratopsModel;
import com.dinocraft.entity.TriceratopsEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TriceratopsRenderer extends GeoEntityRenderer<TriceratopsEntity> {
    public TriceratopsRenderer(EntityRendererProvider.Context context) {
        super(context, new TriceratopsModel());
        this.shadowRadius = 1.8F;
    }
}
