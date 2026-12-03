package com.dinocraft.registry;

import com.dinocraft.block.ContainmentAlarmBlock;
import com.dinocraft.block.DinoFeederBlock;
import com.dinocraft.block.DinoLaserRepellerBlock;
import com.dinocraft.block.ElectricFenceBlock;
import com.dinocraft.block.ParkGateBlock;
import com.dinocraft.DinoCraft;
import com.dinocraft.block.CageMonitorBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.dinocraft.block.DnaSplicerBlock;
import com.dinocraft.block.IncubatorBlock;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DinoCraft.MODID);

    public static final RegistryObject<Block> CAGE_MONITOR = registerBlock("cage_monitor",
            () -> new CageMonitorBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 7)));
    
    public static final RegistryObject<Block> INCUBATOR_BLOCK = registerBlock("incubator_block",
            () -> new IncubatorBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 12)));

    public static final RegistryObject<Block> DNA_SPLICER = registerBlock("dna_splicer",
            () -> new DnaSplicerBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 8)));
        public static final RegistryObject<Block> ELECTRIC_FENCE = registerBlock("electric_fence",
            () -> new ElectricFenceBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .lightLevel(state -> 4)));

    public static final RegistryObject<Block> PARK_GATE = registerBlock("park_gate",
            () -> new ParkGateBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final RegistryObject<Block> DINO_LASER_REPELLER = registerBlock("dino_laser_repeller",
            () -> new DinoLaserRepellerBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 10)));
        public static final RegistryObject<Block> CONTAINMENT_ALARM = registerBlock("containment_alarm",
            () -> new ContainmentAlarmBlock(BlockBehaviour.Properties.of()
                    .strength(2.5F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(ContainmentAlarmBlock.POWERED) ? 15 : 2)));

    public static final RegistryObject<Block> DINO_FEEDER = registerBlock("dino_feeder",
            () -> new DinoFeederBlock(BlockBehaviour.Properties.of()
                    .strength(3.0F)
                    .sound(SoundType.METAL)));

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject<T> toReturn = BLOCKS.register(name, block);
        ModItems.ITEMS.register(name, () -> new BlockItem(toReturn.get(), new Item.Properties()));
        return toReturn;
    }
}
