package com.dinocraft.registry;

import com.dinocraft.DinoCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DinoCraft.MODID);

    public static final RegistryObject<CreativeModeTab> DINO_TAB = TABS.register("dinos",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.dinocraft"))
                    .icon(() -> new ItemStack(ModItems.TREX_TOOTH.get()))
                    .displayItems((params, output) -> {
                        ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                    })
                    .build());
}
