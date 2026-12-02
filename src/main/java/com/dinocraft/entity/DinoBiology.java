package com.dinocraft.entity;

import com.dinocraft.network.DinoSyncPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.PathfinderMob;

import java.util.HashMap;
import java.util.Map;

public class DinoBiology {
    private static final Map<String, Integer> SPECIES_COUNTERS = new HashMap<>();

    public static void initIfNeeded(PathfinderMob dino, String speciesName, float startAgeDays, float adultWeightKg) {
        CompoundTag data = dino.getPersistentData();
        if (!data.contains("DinoID")) {
            int nextNum = SPECIES_COUNTERS.getOrDefault(speciesName, 0) + 1;
            SPECIES_COUNTERS.put(speciesName, nextNum);
            String id = String.format("%s #%02d", speciesName, nextNum);
            data.putString("DinoID", id);
            data.putFloat("AgeDays", startAgeDays);
            data.putFloat("AdultWeight", adultWeightKg);
            data.putFloat("Hunger", 100.0F);
            dino.setCustomName(Component.literal("§e" + id));
            dino.setCustomNameVisible(true);
        }
    }

    public static void tickBiology(PathfinderMob dino, boolean isEating, boolean isDrinking) {
        CompoundTag data = dino.getPersistentData();
        if (!data.contains("DinoID")) return;

        float age = data.getFloat("AgeDays");
        float hunger = data.getFloat("Hunger");

        // Co 20 ticków (1 sekunda): rośnie wiek i lekko spada głód
        if (dino.tickCount % 20 == 0) {
            age += 0.002F; // 1 dzień Minecrafta = 20 minut = pełny przyrost o 2.4 dnia
            hunger = Math.max(0.0F, hunger - 0.08F);

            if (isEating) {
                hunger = Math.min(100.0F, hunger + 8.0F);
            }
            if (isDrinking) {
                hunger = Math.min(100.0F, hunger + 2.0F);
            }

            data.putFloat("AgeDays", age);
            data.putFloat("Hunger", hunger);
            DinoSyncPacket.syncToClients(dino, age, data.getFloat("AdultWeight"));
        }
    }

    public static float getGrowthScale(PathfinderMob dino) {
        float age = dino.getPersistentData().getFloat("AgeDays");
        // Wiek 0 = 0.35x wielkości (pisklę), wiek >= 10 dni = 1.0x (dorosły)
        float progress = Math.min(1.0F, Math.max(0.0F, age / 40.0F));
        return 0.35F + (0.65F * progress);
    }

    public static float getCurrentWeightKg(PathfinderMob dino) {
        float adultWeight = dino.getPersistentData().getFloat("AdultWeight");
        if (adultWeight <= 0) adultWeight = 1000.0F;
        float scale = getGrowthScale(dino);
        return Math.round(adultWeight * (scale * scale * scale) * 10.0F) / 10.0F;
    }

    public static String getDinoID(PathfinderMob dino) {
        return dino.getPersistentData().getString("DinoID");
    }

    public static float getAgeDays(PathfinderMob dino) {
        return Math.round(dino.getPersistentData().getFloat("AgeDays") * 10.0F) / 10.0F;
    }

    public static float getHunger(PathfinderMob dino) {
        return Math.round(dino.getPersistentData().getFloat("Hunger"));
    }
}
