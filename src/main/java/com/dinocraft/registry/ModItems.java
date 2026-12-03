package com.dinocraft.registry;

import com.dinocraft.item.VehicleSpawnItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import com.dinocraft.item.RedFlareItem;
import com.dinocraft.item.ShockProdItem;
import com.dinocraft.item.TranqRifleItem;
import com.dinocraft.item.LaserPointerItem;
import com.dinocraft.DinoCraft;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.dinocraft.item.DnaSyringeItem;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DinoCraft.MODID);

    public static final RegistryObject<Item> TREX_TOOTH = ITEMS.register("trex_tooth",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> RAW_DINO_MEAT = ITEMS.register("raw_dino_meat",
            () -> new Item(new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(4).saturationMod(0.3f).meat().build())));

    public static final RegistryObject<Item> TREX_SPAWN_EGG = ITEMS.register("trex_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TREX, 0x4A5D23, 0x2B2B1A, new Item.Properties()));

    public static final RegistryObject<Item> BRACHIOSAURUS_SPAWN_EGG = ITEMS.register("brachiosaurus_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.BRACHIOSAURUS, 0x6E7F5A, 0xB5A97C, new Item.Properties()));

    public static final RegistryObject<Item> TRICERATOPS_SPAWN_EGG = ITEMS.register("triceratops_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.TRICERATOPS, 0x8A7D55, 0x5E4B3C, new Item.Properties()));

    public static final RegistryObject<Item> VELOCIRAPTOR_SPAWN_EGG = ITEMS.register("velociraptor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.VELOCIRAPTOR, 0x7A5230, 0x2E2E2E, new Item.Properties()));

    public static final RegistryObject<Item> UTAHRAPTOR_SPAWN_EGG = ITEMS.register("utahraptor_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.UTAHRAPTOR, 0x5C4A32, 0x9A3B2A, new Item.Properties()));

    public static final RegistryObject<Item> INDOMINUS_REX_SPAWN_EGG = ITEMS.register("indominus_rex_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.INDOMINUS_REX, 0xD8D8D8, 0xA01010, new Item.Properties()));
    public static final RegistryObject<Item> DNA_SYRINGE = ITEMS.register("dna_syringe",
            () -> new DnaSyringeItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LASER_POINTER_TOOL = ITEMS.register("laser_pointer_tool",
            () -> new LaserPointerItem(new Item.Properties().stacksTo(1)));
        public static final RegistryObject<Item> RED_FLARE = ITEMS.register("red_flare",
            () -> new RedFlareItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> TRANQ_RIFLE = ITEMS.register("tranq_rifle",
            () -> new TranqRifleItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> SHOCK_PROD = ITEMS.register("shock_prod",
            () -> new ShockProdItem(new Item.Properties().stacksTo(1)));
        public static final RegistryObject<Item> JP_JEEP_ITEM = ITEMS.register("jp_jeep_item",
            () -> new VehicleSpawnItem(ModEntities.JP_JEEP, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> GYROSPHERE_ITEM = ITEMS.register("gyrosphere_item",
            () -> new VehicleSpawnItem(ModEntities.GYROSPHERE, new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> ACU_HELMET = ITEMS.register("acu_helmet",
            () -> new ArmorItem(ArmorMaterials.NETHERITE, ArmorItem.Type.HELMET, new Item.Properties()));

    public static final RegistryObject<Item> ACU_CHESTPLATE = ITEMS.register("acu_chestplate",
            () -> new ArmorItem(ArmorMaterials.NETHERITE, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
}
