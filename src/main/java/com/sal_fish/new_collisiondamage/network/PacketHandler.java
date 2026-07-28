package com.sal_fish.new_collisiondamage.network;

import com.sal_fish.new_collisiondamage.NewCollisionDamageMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class PacketHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NewCollisionDamageMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        INSTANCE.registerMessage(id++, SpeedSyncPacket.class,
                SpeedSyncPacket::encode,
                SpeedSyncPacket::decode,
                SpeedSyncPacket::handle);
    }
}