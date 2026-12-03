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

        CoreGeoBone root = findFirstBone("body", "root", "pelvis");
        CoreGeoBone neck1 = findFirstBone("neck1", "neck", "szyja");
        CoreGeoBone neck2 = findFirstBone("neck2", "neck_upper");
        CoreGeoBone head = findFirstBone("head", "glowa");
        CoreGeoBone jaw = findFirstBone("jaw", "lower_jaw", "mouth", "szczeka");
        CoreGeoBone tail = findFirstBone("tail1", "tail", "ogon");

        // 1. Poprawne skalowanie z kompensacją wysokości (zero lewitowania nad ziemią!)
        float scale = DinoBiology.getGrowthScale(animatable);
        if (root != null) {
            root.setScaleX(scale);
            root.setScaleY(scale);
            root.setScaleZ(scale);
            // Obniża punkt obrotu proportionalnie do skali, żeby łapy zawsze dotykały ziemi
            float groundOffset = (1.0F - scale) * 14.0F;
            root.setPosY(root.getPosY() - groundOffset);
        }

        // 2. Idealnie płynne opadanie po strzale usypiającym (60 FPS bez skoków!)
        int sleepTicks = animatable.getPersistentData().getInt("SleepTicks");
        if (sleepTicks > 0) {
            float exactRemaining = Math.max(0.0F, sleepTicks - animationState.getPartialTick());
            float elapsed = 400.0F - exactRemaining; // 400 ticków = 20 sekund snu

            // Płynna krzywa S-curve (ease-in-out) przez pierwsze 35 ticków (~1.75 sek.)
            float fallRaw = Mth.clamp(elapsed / 35.0F, 0.0F, 1.0F);
            float fall = fallRaw * fallRaw * (3.0F - 2.0F * fallRaw);

            // Płynne wstawanie przez ostatnie 35 ticków
            float wakeRaw = Mth.clamp(exactRemaining / 35.0F, 0.0F, 1.0F);
            float wake = wakeRaw * wakeRaw * (3.0F - 2.0F * wakeRaw);

            float collapse = Math.min(fall, wake);

            // Blokuje obracanie się modelu w trakcie snu
            animatable.yBodyRot = animatable.yBodyRotO;
            animatable.yHeadRot = animatable.yHeadRotO;

            if (root != null) {
                root.setRotZ(root.getRotZ() + (1.42F * collapse));
                root.setPosY(root.getPosY() - (9.5F * collapse * scale));
            }
            if (neck1 != null) neck1.setRotX(neck1.getRotX() - (0.38F * collapse));
            if (neck2 != null) neck2.setRotX(neck2.getRotX() - (0.25F * collapse));
            if (head != null) head.setRotX(head.getRotX() - (0.22F * collapse));
            if (jaw != null) jaw.setRotX(0.0F); // Domknięty pysk podczas snu
            if (tail != null) tail.setRotX(tail.getRotX() - (0.32F * collapse));
            return;
        }

        // 3. Picie i jedzenie
        boolean drinking = false;
        boolean eating = false;
        try {
            drinking = (boolean) animatable.getClass().getMethod("isDrinking").invoke(animatable);
            eating = (boolean) animatable.getClass().getMethod("isEating").invoke(animatable);
        } catch (Exception ignored) {
        }

        if (!drinking && !eating) return;

        float time = (animatable.tickCount + animationState.getPartialTick());

        if (drinking) {
            if (neck1 != null) neck1.setRotX(neck1.getRotX() - 0.55F);
            if (neck2 != null) neck2.setRotX(neck2.getRotX() - 0.45F);
            if (head != null) head.setRotX(head.getRotX() + 0.35F);
            if (jaw != null) {
                float sip = (Mth.sin(time * 0.45F) + 1.0F) * 0.12F;
                jaw.setRotX(jaw.getRotX() - sip);
            }
        } else if (eating) {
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
            if (bone != null) return bone;
        }
        return null;
    }
}
