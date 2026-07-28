package com.sal_fish.new_collisiondamage.network;

import com.sal_fish.new_collisiondamage.handler.CollisionEventHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SpeedSyncPacket {
    private final double speed;

    public SpeedSyncPacket(double speed) {
        this.speed = speed;
    }

    public static void encode(SpeedSyncPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.speed);
    }

    public static SpeedSyncPacket decode(FriendlyByteBuf buf) {
        return new SpeedSyncPacket(buf.readDouble());
    }

    public static void handle(SpeedSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                player.getPersistentData().putDouble(CollisionEventHandler.SPEED_KEY, msg.speed);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}