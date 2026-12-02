package com.dinocraft.registry;

import com.dinocraft.DinoCraft;
import com.dinocraft.entity.BrachiosaurusEntity;
import com.dinocraft.entity.IndominusRexEntity;
import com.dinocraft.entity.TRexEntity;
import com.dinocraft.entity.TriceratopsEntity;
import com.dinocraft.entity.UtahraptorEntity;
import com.dinocraft.entity.VelociraptorEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, DinoCraft.MODID);

    public static final RegistryObject<EntityType<TRexEntity>> TREX = ENTITIES.register("trex",
            () -> EntityType.Builder.of(TRexEntity::new, MobCategory.MONSTER)
                    .sized(3.0f, 5.0f)
                    .clientTrackingRange(16)
                    .build("trex"));

    public static final RegistryObject<EntityType<BrachiosaurusEntity>> BRACHIOSAURUS = ENTITIES.register("brachiosaurus",
            () -> EntityType.Builder.of(BrachiosaurusEntity::new, MobCategory.CREATURE)
                    .sized(5.0f, 12.0f)
                    .clientTrackingRange(24)
                    .build("brachiosaurus"));

    public static final RegistryObject<EntityType<TriceratopsEntity>> TRICERATOPS = ENTITIES.register("triceratops",
            () -> EntityType.Builder.of(TriceratopsEntity::new, MobCategory.CREATURE)
                    .sized(3.2f, 2.8f)
                    .clientTrackingRange(16)
                    .build("triceratops"));

    public static final RegistryObject<EntityType<VelociraptorEntity>> VELOCIRAPTOR = ENTITIES.register("velociraptor",
            () -> EntityType.Builder.of(VelociraptorEntity::new, MobCategory.MONSTER)
                    .sized(0.8f, 1.2f)
                    .clientTrackingRange(10)
                    .build("velociraptor"));

    public static final RegistryObject<EntityType<UtahraptorEntity>> UTAHRAPTOR = ENTITIES.register("utahraptor",
            () -> EntityType.Builder.of(UtahraptorEntity::new, MobCategory.MONSTER)
                    .sized(1.0f, 2.2f)
                    .clientTrackingRange(12)
                    .build("utahraptor"));

    public static final RegistryObject<EntityType<IndominusRexEntity>> INDOMINUS_REX = ENTITIES.register("indominus_rex",
            () -> EntityType.Builder.of(IndominusRexEntity::new, MobCategory.MONSTER)
                    .sized(3.5f, 6.0f)
                    .clientTrackingRange(24)
                    .build("indominus_rex"));
}
