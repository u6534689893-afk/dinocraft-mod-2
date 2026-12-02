package com.dinocraft.client.render;

import com.dinocraft.client.model.IndominusRexModel;
import com.dinocraft.entity.IndominusRexEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class IndominusRexRenderer extends GeoEntityRenderer<IndominusRexEntity> {
    private static final float CAMOUFLAGE_ALPHA = 1.0F;

    public IndominusRexRenderer(EntityRendererProvider.Context context) {
        super(context, new IndominusRexModel());
        this.shadowRadius = 2.2F;
    }

    @Override
    public RenderType getRenderType(IndominusRexEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        if (animatable.isCamouflaged()) {
            return RenderType.entityTranslucent(texture);
        }
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    public void actuallyRender(PoseStack poseStack, IndominusRexEntity animatable, BakedGeoModel model,
                               RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                               boolean isReRender, float partialTick, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        float finalAlpha = animatable.isCamouflaged() ? CAMOUFLAGE_ALPHA : alpha;
        super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender,
                partialTick, packedLight, packedOverlay, red, green, blue, finalAlpha);
    }
}
