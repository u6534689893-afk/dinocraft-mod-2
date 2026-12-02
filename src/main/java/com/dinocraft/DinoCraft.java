package com.dinocraft;

import com.dinocraft.registry.ModBlocks;
import com.dinocraft.registry.ModEntities;
import com.dinocraft.registry.ModItems;
import com.dinocraft.registry.ModSounds;
import com.dinocraft.registry.ModTabs;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import com.dinocraft.network.DinoSyncPacket;

@Mod(DinoCraft.MODID)
public class DinoCraft {
    public static final String MODID = "dinocraft";

    public DinoCraft() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModTabs.TABS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        DinoSyncPacket.register();
    }
}
