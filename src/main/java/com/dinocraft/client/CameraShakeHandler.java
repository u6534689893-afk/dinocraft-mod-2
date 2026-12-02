package com.dinocraft.client;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.BrachiosaurusEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DinoCraft.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class CameraShakeHandler {
    private static final double RANGE = 24.0D;

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) {
            return;
        }

        float strength = 0.0F;
        for (BrachiosaurusEntity dino : minecraft.level.getEntitiesOfClass(
                BrachiosaurusEntity.class, player.getBoundingBox().inflate(RANGE))) {
            if (dino.walkAnimation.speed() > 0.05F) {
                float proximity = (float) (1.0D - dino.distanceTo(player) / RANGE);
                strength = Math.max(strength, proximity);
            }
        }

        if (strength > 0.0F) {
            float time = player.tickCount + (float) event.getPartialTick();
            event.setPitch(event.getPitch() + Mth.sin(time * 0.9F) * 0.35F * strength);
            event.setRoll(event.getRoll() + Mth.cos(time * 0.7F) * 0.2F * strength);
        }
    }
}
