package com.dinocraft.registry;

import com.dinocraft.DinoCraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DinoCraft.MODID);

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(DinoCraft.MODID, name)));
    }

    public static final RegistryObject<SoundEvent> TREX_ROAR = register("trex_roar");
    public static final RegistryObject<SoundEvent> TREX_AMBIENT = register("trex_ambient");
    public static final RegistryObject<SoundEvent> TREX_HURT = register("trex_hurt");
    public static final RegistryObject<SoundEvent> TREX_DEATH = register("trex_death");
    public static final RegistryObject<SoundEvent> TREX_STEP = register("trex_step");

    public static final RegistryObject<SoundEvent> BRACHIO_CALL = register("brachio_call");
    public static final RegistryObject<SoundEvent> BRACHIO_HURT = register("brachio_hurt");
    public static final RegistryObject<SoundEvent> BRACHIO_DEATH = register("brachio_death");
    public static final RegistryObject<SoundEvent> BRACHIO_STEP = register("brachio_step");

    public static final RegistryObject<SoundEvent> TRICERATOPS_CALL = register("triceratops_call");
    public static final RegistryObject<SoundEvent> TRICERATOPS_HURT = register("triceratops_hurt");
    public static final RegistryObject<SoundEvent> TRICERATOPS_DEATH = register("triceratops_death");
    public static final RegistryObject<SoundEvent> TRICERATOPS_STEP = register("triceratops_step");

    public static final RegistryObject<SoundEvent> RAPTOR_HISS = register("raptor_hiss");
    public static final RegistryObject<SoundEvent> RAPTOR_HURT = register("raptor_hurt");
    public static final RegistryObject<SoundEvent> RAPTOR_DEATH = register("raptor_death");
    public static final RegistryObject<SoundEvent> RAPTOR_STEP = register("raptor_step");

    public static final RegistryObject<SoundEvent> UTAHRAPTOR_HISS = register("utahraptor_hiss");
    public static final RegistryObject<SoundEvent> UTAHRAPTOR_HURT = register("utahraptor_hurt");
    public static final RegistryObject<SoundEvent> UTAHRAPTOR_DEATH = register("utahraptor_death");
    public static final RegistryObject<SoundEvent> UTAHRAPTOR_STEP = register("utahraptor_step");

    public static final RegistryObject<SoundEvent> INDOMINUS_ROAR = register("indominus_roar");
    public static final RegistryObject<SoundEvent> INDOMINUS_AMBIENT = register("indominus_ambient");
    public static final RegistryObject<SoundEvent> INDOMINUS_HURT = register("indominus_hurt");
    public static final RegistryObject<SoundEvent> INDOMINUS_DEATH = register("indominus_death");
    public static final RegistryObject<SoundEvent> INDOMINUS_STEP = register("indominus_step");
}
