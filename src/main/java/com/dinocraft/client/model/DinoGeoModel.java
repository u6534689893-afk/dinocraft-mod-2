package com.dinocraft.client.model;

import com.dinocraft.entity.DinoBiology;
import com.dinocraft.entity.DinoNeedsGoal;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public abstract class DinoGeoModel<T extends PathfinderMob & GeoEntity & DinoNeedsGoal.DinoNeedsHandler> extends GeoModel<T> {

    @Override
    public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> animationState) {
        super.setCustomAnimations(animatable, instanceId, animationState);
                float scale = DinoBiology.getGrowthScale(animatable);
        CoreGeoBone root = findFirstBone("body", "root", "pelvis");
        if (root != null) {
            root.setScaleX(scale);
            root.setScaleY(scale);
            root.setScaleZ(scale);
        }
                int sleepTicks = animatable.getPersistentData().getInt("SleepTicks");
        if (sleepTicks > 0) {
            // Płynne opadanie na bok przez pierwsze 45 ticków (~2.2 sek.) i płynne wstawanie pod koniec
            float fallProgress = Math.min(1.0F, (600 - sleepTicks + animationState.getPartialTick()) / 45.0F);
            float wakeProgress = Math.min(1.0F, (sleepTicks - animationState.getPartialTick()) / 40.0F);
            float collapse = Math.min(fallProgress, wakeProgress);

            if (root != null) {
                root.setRotZ(root.getRotZ() + (1.48F * collapse)); // Przewrócenie na bok (~85 stopni)
                root.setPosY(root.getPosY() - (11.0F * collapse)); // Opadnięcie całego tułowia na ziemię
            }
            CoreGeoBone n1 = findFirstBone("neck1", "neck", "szyja");
            CoreGeoBone hd = findFirstBone("head", "glowa");
            CoreGeoBone tail = findFirstBone("tail1", "tail", "ogon");
            if (n1 != null) n1.setRotX(n1.getRotX() - (0.35F * collapse));
            if (hd != null) hd.setRotX(hd.getRotX() - (0.25F * collapse));
            if (tail != null) tail.setRotX(tail.getRotX() - (0.30F * collapse));
            return;
        }
        boolean drinking = false;
        boolean eating = false;
        try {
            drinking = (boolean) animatable.getClass().getMethod("isDrinking").invoke(animatable);
            eating = (boolean) animatable.getClass().getMethod("isEating").invoke(animatable);
        } catch (Exception ignored) {
        }

        if (!drinking && !eating) {
            return;
        }

        // Szukamy kości szyi, głowy i szczęki (obsługuje różne warianty nazw w modelach)
        CoreGeoBone neck1 = findFirstBone("neck1", "neck", "szyja");
        CoreGeoBone neck2 = findFirstBone("neck2", "neck_upper");
        CoreGeoBone head = findFirstBone("head", "glowa");
        CoreGeoBone jaw = findFirstBone("jaw", "lower_jaw", "mouth", "szczeka");

        float time = (animatable.tickCount + animationState.getPartialTick());

        if (drinking) {
            // Schylenie szyi i głowy mocno w dół do wody + delikatne picie szczęką
            if (neck1 != null) neck1.setRotX(neck1.getRotX() - 0.55F);
            if (neck2 != null) neck2.setRotX(neck2.getRotX() - 0.45F);
            if (head != null) head.setRotX(head.getRotX() + 0.35F);
            if (jaw != null) {
                float sip = (Mth.sin(time * 0.45F) + 1.0F) * 0.12F;
                jaw.setRotX(jaw.getRotX() - sip);
            }
        } else if (eating) {
            // Schylenie szyi do jedzenia + wyraźne otwieranie i zamykanie pyska (kłapanie)
            if (neck1 != null) neck1.setRotX(neck1.getRotX() - 0.42F);
            if (neck2 != null) neck2.setRotX(neck2.getRotX() - 0.32F);
            if (head != null) head.setRotX(head.getRotX() + 0.25F);
            if (jaw != null) {
                float chomp = (Mth.sin(time * 0.65F) + 1.0F) * 0.32F;
                jaw.setRotX(jaw.getRotX() - chomp);
            }
        }
    }

    private CoreGeoBone findFirstBone(String... names) {
        for (String name : names) {
            CoreGeoBone bone = this.getAnimationProcessor().getBone(name);
            if (bone != null) {
                return bone;
            }
        }
        return null;
    }
}
