package com.dinocraft.client.render;

import com.dinocraft.client.model.BrachiosaurusModel;
import com.dinocraft.entity.BrachiosaurusEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BrachiosaurusRenderer extends GeoEntityRenderer<BrachiosaurusEntity> {
    public BrachiosaurusRenderer(EntityRendererProvider.Context context) {
        super(context, new BrachiosaurusModel());
        this.shadowRadius = 3.5F;
    }
}
