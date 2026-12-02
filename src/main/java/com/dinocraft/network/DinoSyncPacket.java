package com.dinocraft.network;

import com.dinocraft.DinoCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

public class DinoSyncPacket {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DinoCraft.MODID, "sync"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private final int entityId;
    private final float ageDays;
    private final float adultWeight;

    public DinoSyncPacket(int entityId, float ageDays, float adultWeight) {
        this.entityId = entityId;
        this.ageDays = ageDays;
        this.adultWeight = adultWeight;
    }

    public static void register() {
        CHANNEL.registerMessage(0, DinoSyncPacket.class,
                (msg, buf) -> {
                    buf.writeInt(msg.entityId);
                    buf.writeFloat(msg.ageDays);
                    buf.writeFloat(msg.adultWeight);
                },
                buf -> new DinoSyncPacket(buf.readInt(), buf.readFloat(), buf.readFloat()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        if (Minecraft.getInstance().level != null) {
                            Entity e = Minecraft.getInstance().level.getEntity(msg.entityId);
                            if (e != null) {
                                e.getPersistentData().putFloat("AgeDays", msg.ageDays);
                                e.getPersistentData().putFloat("AdultWeight", msg.adultWeight);
                            }
                        }
                    });
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void syncToClients(Entity entity, float ageDays, float adultWeight) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                new DinoSyncPacket(entity.getId(), ageDays, adultWeight));
    }
}
