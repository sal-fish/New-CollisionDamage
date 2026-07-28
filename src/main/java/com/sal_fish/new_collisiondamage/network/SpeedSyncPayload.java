package com.sal_fish.new_collisiondamage.network;

import com.sal_fish.new_collisiondamage.handler.CollisionEventHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import org.jetbrains.annotations.NotNull;

public record SpeedSyncPayload(double speed) implements CustomPacketPayload {
    public static final Type<@NotNull SpeedSyncPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("new_collisiondamage", "speed_sync"));

    public static final StreamCodec<@NotNull FriendlyByteBuf, @NotNull SpeedSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeDouble(payload.speed),
                    buf -> new SpeedSyncPayload(buf.readDouble())
            );

    @Override
    public @NotNull Type<? extends @NotNull CustomPacketPayload> type() {
        return TYPE;
    }

    public static class Handler implements IPayloadHandler<@NotNull SpeedSyncPayload> {
        @Override
        public void handle(@NotNull SpeedSyncPayload payload, IPayloadContext context) {
            context.enqueueWork(() -> {
                Player player = context.player();
                if (player != null) {
                    player.getPersistentData().putDouble(CollisionEventHandler.SPEED_KEY, payload.speed());
                }
            });
        }
    }
}