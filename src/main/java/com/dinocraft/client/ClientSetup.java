package com.dinocraft.client;

import com.dinocraft.client.renderer.VehicleRenderers;
import com.dinocraft.DinoCraft;
import com.dinocraft.client.render.BrachiosaurusRenderer;
import com.dinocraft.client.render.IndominusRexRenderer;
import com.dinocraft.client.render.TRexRenderer;
import com.dinocraft.client.render.TriceratopsRenderer;
import com.dinocraft.client.render.UtahraptorRenderer;
import com.dinocraft.client.render.VelociraptorRenderer;
import com.dinocraft.registry.ModEntities;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DinoCraft.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.TREX.get(), TRexRenderer::new);
        event.registerEntityRenderer(ModEntities.BRACHIOSAURUS.get(), BrachiosaurusRenderer::new);
        event.registerEntityRenderer(ModEntities.TRICERATOPS.get(), TriceratopsRenderer::new);
        event.registerEntityRenderer(ModEntities.VELOCIRAPTOR.get(), VelociraptorRenderer::new);
        event.registerEntityRenderer(ModEntities.UTAHRAPTOR.get(), UtahraptorRenderer::new);
        event.registerEntityRenderer(ModEntities.INDOMINUS_REX.get(), IndominusRexRenderer::new);
        event.registerEntityRenderer(ModEntities.JP_JEEP.get(), VehicleRenderers.JeepRenderer::new);
        event.registerEntityRenderer(ModEntities.GYROSPHERE.get(), VehicleRenderers.GyrosphereRenderer::new);
    }
}
