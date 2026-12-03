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
import net.minecraft.util.Mth;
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

            // 1. Podłoga i podwozie (ciemna stal)
            drawBox(poseStack, vc, light, -0.92F, 0.36F, -1.65F, 0.92F, 0.52F, 1.72F, 0.18F, 0.19F, 0.21F, 1.0F);

            // 2. Tylna paka i boki kabiny (szaro-beżowy lakier piaskowy jak na zdjęciu)
            drawBox(poseStack, vc, light, -0.95F, 0.52F, -1.62F, -0.78F, 1.05F, 0.45F, 0.76F, 0.72F, 0.62F, 1.0F);
            drawBox(poseStack, vc, light, 0.78F, 0.52F, -1.62F, 0.95F, 1.05F, 0.45F, 0.76F, 0.72F, 0.62F, 1.0F);
            drawBox(poseStack, vc, light, -0.95F, 0.52F, -1.65F, 0.95F, 1.05F, -1.48F, 0.76F, 0.72F, 0.62F, 1.0F);

            // 3. Maska silnika (z przodu, Z od 0.45 do 1.65)
            drawBox(poseStack, vc, light, -0.92F, 0.52F, 0.45F, 0.92F, 1.08F, 1.65F, 0.76F, 0.72F, 0.62F, 1.0F);

            // 4. Kultowe czerwono-pomarańczowe pasy Jurassic Park na masce, drzwiach i z tyłu!
            drawBox(poseStack, vc, light, -0.96F, 0.53F, 0.38F, 0.96F, 1.09F, 0.78F, 0.85F, 0.18F, 0.12F, 1.0F);
            drawBox(poseStack, vc, light, -0.96F, 0.53F, -1.15F, -0.77F, 1.06F, -0.82F, 0.85F, 0.18F, 0.12F, 1.0F);
            drawBox(poseStack, vc, light, 0.77F, 0.53F, -1.15F, 0.96F, 1.06F, -0.82F, 0.85F, 0.18F, 0.12F, 1.0F);

            // 5. Przednia szyba w czerwonej ramie z wycieraczkami (dokładnie jak na zdjęciu!)
            drawBox(poseStack, vc, light, -0.92F, 1.08F, 0.42F, -0.80F, 1.68F, 0.54F, 0.85F, 0.18F, 0.12F, 1.0F);
            drawBox(poseStack, vc, light, 0.80F, 1.08F, 0.42F, 0.92F, 1.68F, 0.54F, 0.85F, 0.18F, 0.12F, 1.0F);
            drawBox(poseStack, vc, light, -0.92F, 1.58F, 0.42F, 0.92F, 1.70F, 0.54F, 0.85F, 0.18F, 0.12F, 1.0F);
            drawBox(poseStack, vc, light, -0.92F, 1.08F, 0.42F, 0.92F, 1.18F, 0.54F, 0.85F, 0.18F, 0.12F, 1.0F);

            // 6. Pałąki klatki bezpieczeństwa (rollbar) nad paką z tyłu jak w Wranglerze!
            drawBox(poseStack, vc, light, -0.86F, 1.05F, -0.35F, -0.76F, 1.68F, -0.25F, 0.58F, 0.53F, 0.45F, 1.0F);
            drawBox(poseStack, vc, light, 0.76F, 1.05F, -0.35F, 0.86F, 1.68F, -0.25F, 0.58F, 0.53F, 0.45F, 1.0F);
            drawBox(poseStack, vc, light, -0.86F, 1.60F, -0.35F, 0.86F, 1.68F, -0.25F, 0.58F, 0.53F, 0.45F, 1.0F);
            // Ukośne rury klatki do tyłu
            drawBox(poseStack, vc, light, -0.85F, 1.05F, -1.55F, -0.77F, 1.58F, -1.45F, 0.58F, 0.53F, 0.45F, 1.0F);
            drawBox(poseStack, vc, light, 0.77F, 1.05F, -1.55F, 0.85F, 1.58F, -1.45F, 0.58F, 0.53F, 0.45F, 1.0F);

            // 7. Fotele w kabinie i kierownica
            drawBox(poseStack, vc, light, -0.68F, 0.52F, -0.35F, -0.18F, 1.15F, -0.15F, 0.24F, 0.22F, 0.20F, 1.0F);
            drawBox(poseStack, vc, light, 0.18F, 0.52F, -0.35F, 0.68F, 1.15F, -0.15F, 0.24F, 0.22F, 0.20F, 1.0F);
            drawBox(poseStack, vc, light, 0.30F, 0.85F, 0.25F, 0.58F, 1.12F, 0.33F, 0.12F, 0.12F, 0.14F, 1.0F);

            // 8. Przedni zderzak, wyciągarka i świecące reflektory!
            drawBox(poseStack, vc, light, -1.02F, 0.38F, 1.65F, 1.02F, 0.54F, 1.84F, 0.16F, 0.16F, 0.18F, 1.0F);
            int lampLight = entity.areHeadlightsOn() ? 15728880 : light;
            drawBox(poseStack, vc, lampLight, -0.74F, 0.78F, 1.64F, -0.46F, 0.98F, 1.70F, 1.0F, 0.96F, 0.75F, 1.0F);
            drawBox(poseStack, vc, lampLight, 0.46F, 0.78F, 1.64F, 0.74F, 0.98F, 1.70F, 1.0F, 0.96F, 0.75F, 1.0F);

            // 9. 4 duże opony terenowe z CZERWONYMI felgami (jak na zdjęciu!) + koło zapasowe z tyłu!
            float[][] wheels = {{-1.06F, 1.05F}, {0.82F, 1.05F}, {-1.06F, -1.05F}, {0.82F, -1.05F}};
            for (float[] w : wheels) {
                // Czarna opona
                drawBox(poseStack, vc, light, w[0], 0.0F, w[1] - 0.38F, w[0] + 0.24F, 0.74F, w[1] + 0.38F, 0.10F, 0.10F, 0.12F, 1.0F);
                // Czerwona felga w środku koła
                float rimX1 = w[0] < 0 ? w[0] - 0.02F : w[0] + 0.04F;
                float rimX2 = w[0] < 0 ? w[0] + 0.20F : w[0] + 0.26F;
                drawBox(poseStack, vc, light, rimX1, 0.18F, w[1] - 0.20F, rimX2, 0.56F, w[1] + 0.20F, 0.85F, 0.16F, 0.12F, 1.0F);
            }
            // Koło zapasowe z tyłu Jeepa
            drawBox(poseStack, vc, light, -0.36F, 0.48F, -1.84F, 0.36F, 1.18F, -1.64F, 0.10F, 0.10F, 0.12F, 1.0F);
            drawBox(poseStack, vc, light, -0.18F, 0.66F, -1.86F, 0.18F, 1.00F, -1.63F, 0.85F, 0.16F, 0.12F, 1.0F);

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
            float radius = 1.72F; // Średnica 3.44 bloka (wysokość 3.5 bloka — głowa w pełni w środku!)
            float centerY = 1.75F;

            VertexConsumer solid = buffer.getBuffer(RenderType.entitySolid(WHITE_TEX));

            // 1. Srebrna podłoga i podstawa żyroskopu w środku
            drawBox(poseStack, solid, light, -0.95F, 0.35F, -0.85F, 0.95F, 0.55F, 0.85F, 0.65F, 0.70F, 0.76F, 1.0F);

            // 2. Dwa niebiesko-czarne fotele kubełkowe jak na zdjęciu z Jurassic World!
            for (float side : new float[]{-0.45F, 0.45F}) {
                // Siedzisko niebieskie
                drawBox(poseStack, solid, light, side - 0.28F, 0.55F, -0.35F, side + 0.28F, 0.72F, 0.25F, 0.10F, 0.48F, 0.92F, 1.0F);
                // Oparcie niebieskie
                drawBox(poseStack, solid, light, side - 0.26F, 0.72F, -0.38F, side + 0.26F, 1.48F, -0.22F, 0.10F, 0.48F, 0.92F, 1.0F);
                // Czarne wstawki i zagłówek
                drawBox(poseStack, solid, light, side - 0.16F, 0.85F, -0.21F, side + 0.16F, 1.35F, -0.18F, 0.14F, 0.16F, 0.20F, 1.0F);
                drawBox(poseStack, solid, light, side - 0.15F, 1.50F, -0.36F, side + 0.15F, 1.72F, -0.22F, 0.18F, 0.20F, 0.24F, 1.0F);
            }

            // 3. Tablica Rozdzielcza i podświetlony ekran sterowania przed graczem!
            drawBox(poseStack, solid, light, -0.82F, 0.75F, 0.55F, 0.82F, 1.05F, 0.85F, 0.16F, 0.20F, 0.26F, 1.0F);
            // Świecący niebiesko-turkusowy ekran na tablicy rozdzielczej
            drawBox(poseStack, solid, 15728880, -0.55F, 0.88F, 0.52F, 0.55F, 1.12F, 0.56F, 0.10F, 0.85F, 1.0F, 1.0F);
            // Środkowy drążek sterowniczy (joystick)
            drawBox(poseStack, solid, light, -0.06F, 0.55F, 0.15F, 0.06F, 0.95F, 0.27F, 0.22F, 0.25F, 0.30F, 1.0F);

            // 4. Obracające się boczne obręcze żyroskopu (24 segmenty koła po lewej i prawej stronie!)
            int ringSegs = 24;
            for (int i = 0; i < ringSegs; i++) {
                float a1 = (float) (2.0 * Math.PI * i / ringSegs) + (entity.wheelSpin * 0.05F);
                float a2 = (float) (2.0 * Math.PI * (i + 1) / ringSegs) + (entity.wheelSpin * 0.05F);
                float y1 = centerY + Mth.sin(a1) * (radius - 0.04F);
                float z1 = Mth.cos(a1) * (radius - 0.04F);
                float y2 = centerY + Mth.sin(a2) * (radius - 0.04F);
                float z2 = Mth.cos(a2) * (radius - 0.04F);

                drawBox(poseStack, solid, light, -1.08F, Math.min(y1, y2) - 0.06F, Math.min(z1, z2) - 0.06F,
                        -0.96F, Math.max(y1, y2) + 0.06F, Math.max(z1, z2) + 0.06F, 0.72F, 0.78F, 0.85F, 1.0F);
                drawBox(poseStack, solid, light, 0.96F, Math.min(y1, y2) - 0.06F, Math.min(z1, z2) - 0.06F,
                        1.08F, Math.max(y1, y2) + 0.06F, Math.max(z1, z2) + 0.06F, 0.72F, 0.78F, 0.85F, 1.0F);
            }

            // 5. Prawdziwa okrągła szklana Sfera 3D (12 pasów szerokości x 20 segmentów obwodu!)
            VertexConsumer glass = buffer.getBuffer(RenderType.entityTranslucent(GLASS_TEX));
            Matrix4f mat = poseStack.last().pose();
            int stacks = 12;
            int slices = 20;
            for (int i = 0; i < stacks; i++) {
                float phi1 = (float) (-Math.PI / 2.0 + Math.PI * i / stacks);
                float phi2 = (float) (-Math.PI / 2.0 + Math.PI * (i + 1) / stacks);
                float r1 = Mth.cos(phi1) * radius;
                float y1 = centerY + Mth.sin(phi1) * radius;
                float r2 = Mth.cos(phi2) * radius;
                float y2 = centerY + Mth.sin(phi2) * radius;

                for (int j = 0; j < slices; j++) {
                    float th1 = (float) (2.0 * Math.PI * j / slices);
                    float th2 = (float) (2.0 * Math.PI * (j + 1) / slices);

                    float x11 = r1 * Mth.cos(th1), z11 = r1 * Mth.sin(th1);
                    float x12 = r1 * Mth.cos(th2), z12 = r1 * Mth.sin(th2);
                    float x22 = r2 * Mth.cos(th2), z22 = r2 * Mth.sin(th2);
                    float x21 = r2 * Mth.cos(th1), z21 = r2 * Mth.sin(th1);

                    quad(glass, mat, light, x11, y1, z11, x12, y1, z12, x22, y2, z22, x21, y2, z21,
                            Mth.cos(th1), Mth.sin(phi1), Mth.sin(th1), 0.72F, 0.90F, 1.0F, 0.36F);
                }
            }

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
