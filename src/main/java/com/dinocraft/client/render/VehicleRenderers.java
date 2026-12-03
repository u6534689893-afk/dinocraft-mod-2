package com.dinocraft.client.renderer;

import com.dinocraft.entity.vehicle.GyrosphereEntity;
import com.dinocraft.entity.vehicle.JpJeepEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public class VehicleRenderers {
    private static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
    private static final ResourceLocation GLASS_TEX = new ResourceLocation("minecraft", "textures/block/light_blue_stained_glass.png");

    public static class JeepRenderer extends EntityRenderer<JpJeepEntity> {
        public JeepRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(JpJeepEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            VertexConsumer vc = buffer.getBuffer(RenderType.entitySolid(WHITE_TEX));

            // Podwozie i karoseria (beżowy piaskowy kolor Jurassic Park)
            drawBox(poseStack, vc, light, -0.95F, 0.35F, -1.45F, 0.95F, 0.95F, 1.45F, 0.86F, 0.80F, 0.65F, 1.0F);
            // Czerwony pas wzdłuż maski i boków
            drawBox(poseStack, vc, light, -0.98F, 0.60F, -1.46F, 0.98F, 0.78F, 1.46F, 0.82F, 0.14F, 0.14F, 1.0F);
            // Przednia szyba i rama
            drawBox(poseStack, vc, light, -0.90F, 0.95F, 0.35F, 0.90F, 1.55F, 0.45F, 0.25F, 0.28F, 0.32F, 1.0F);
            // 4 czarne koła terenowe
            drawBox(poseStack, vc, light, -1.10F, 0.0F, 0.65F, -0.85F, 0.55F, 1.25F, 0.12F, 0.12F, 0.14F, 1.0F);
            drawBox(poseStack, vc, light, 0.85F, 0.0F, 0.65F, 1.10F, 0.55F, 1.25F, 0.12F, 0.12F, 0.14F, 1.0F);
            drawBox(poseStack, vc, light, -1.10F, 0.0F, -1.25F, -0.85F, 0.55F, -0.65F, 0.12F, 0.12F, 0.14F, 1.0F);
            drawBox(poseStack, vc, light, 0.85F, 0.0F, -1.25F, 1.10F, 0.55F, -0.65F, 0.12F, 0.12F, 0.14F, 1.0F);

            poseStack.popPose();
            super.render(entity, yaw, partialTicks, poseStack, buffer, light);
        }

        @Override
        public ResourceLocation getTextureLocation(JpJeepEntity entity) {
            return WHITE_TEX;
        }
    }

    public static class GyrosphereRenderer extends EntityRenderer<GyrosphereEntity> {
        public GyrosphereRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public void render(GyrosphereEntity entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));

            // Wewnętrzny ciemny fotel pasażera
            VertexConsumer solid = buffer.getBuffer(RenderType.entitySolid(WHITE_TEX));
            drawBox(poseStack, solid, light, -0.45F, 0.25F, -0.45F, 0.45F, 0.85F, 0.45F, 0.20F, 0.22F, 0.26F, 1.0F);

            // Zewnętrzna przezroczysta sfera pancerna
            VertexConsumer glass = buffer.getBuffer(RenderType.entityTranslucent(GLASS_TEX));
            drawBox(poseStack, glass, light, -0.95F, 0.05F, -0.95F, 0.95F, 1.95F, 0.95F, 0.75F, 0.92F, 1.0F, 0.45F);

            poseStack.popPose();
            super.render(entity, yaw, partialTicks, poseStack, buffer, light);
        }

        @Override
        public ResourceLocation getTextureLocation(GyrosphereEntity entity) {
            return GLASS_TEX;
        }
    }

    private static void drawBox(PoseStack ps, VertexConsumer vc, int light,
                                float x1, float y1, float z1, float x2, float y2, float z2,
                                float r, float g, float b, float a) {
        Matrix4f m = ps.last().pose();
        quad(vc, m, light, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, 0, 0, 1, r, g, b, a);
        quad(vc, m, light, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, 0, 0, -1, r, g, b, a);
        quad(vc, m, light, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, 0, 1, 0, r, g, b, a);
        quad(vc, m, light, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, 0, -1, 0, r, g, b, a);
        quad(vc, m, light, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, -1, 0, 0, r, g, b, a);
        quad(vc, m, light, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, 1, 0, 0, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, int light,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float nx, float ny, float nz, float r, float g, float b, float a) {
        vc.vertex(m, x1, y1, z1).color(r, g, b, a).uv(0, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, a).uv(1, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, a).uv(1, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nx, ny, nz).endVertex();
        vc.vertex(m, x4, y4, z4).color(r, g, b, a).uv(0, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(nx, ny, nz).endVertex();
    }
}
