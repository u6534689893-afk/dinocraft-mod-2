package com.dinocraft.network;

import com.dinocraft.DinoCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class DinoSyncPacket {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DinoCraft.MODID, "sync"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private final int entityId;
    private final float ageDays;
    private final float adultWeight;
    private final int sleepTicks;

    public DinoSyncPacket(int entityId, float ageDays, float adultWeight, int sleepTicks) {
        this.entityId = entityId;
        this.ageDays = ageDays;
        this.adultWeight = adultWeight;
        this.sleepTicks = sleepTicks;
    }

    public static void register() {
        CHANNEL.registerMessage(0, DinoSyncPacket.class,
                (msg, buf) -> {
                    buf.writeInt(msg.entityId);
                    buf.writeFloat(msg.ageDays);
                    buf.writeFloat(msg.adultWeight);
                    buf.writeInt(msg.sleepTicks);
                },
                buf -> new DinoSyncPacket(buf.readInt(), buf.readFloat(), buf.readFloat(), buf.readInt()),
                (msg, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        if (Minecraft.getInstance().level != null) {
                            Entity e = Minecraft.getInstance().level.getEntity(msg.entityId);
                            if (e != null) {
                                e.getPersistentData().putFloat("AgeDays", msg.ageDays);
                                e.getPersistentData().putFloat("AdultWeight", msg.adultWeight);
                                e.getPersistentData().putInt("SleepTicks", msg.sleepTicks);
                            }
                        }
                    });
                    ctx.get().setPacketHandled(true);
                });
    }

    public static void syncToClients(Entity entity, float ageDays, float adultWeight) {
        syncToClients(entity, ageDays, adultWeight, entity.getPersistentData().getInt("SleepTicks"));
    }

    public static void syncToClients(Entity entity, float ageDays, float adultWeight, int sleepTicks) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                new DinoSyncPacket(entity.getId(), ageDays, adultWeight, sleepTicks));
    }
}
