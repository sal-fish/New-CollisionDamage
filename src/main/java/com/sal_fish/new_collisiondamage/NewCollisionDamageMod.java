package com.sal_fish.new_collisiondamage;

import com.sal_fish.new_collisiondamage.config.Config;
import com.sal_fish.new_collisiondamage.effect.CollisionDamageEffect;
import com.sal_fish.new_collisiondamage.handler.CollisionEventHandler;
import com.sal_fish.new_collisiondamage.network.SpeedSyncPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

@Mod(NewCollisionDamageMod.MOD_ID)
public class NewCollisionDamageMod {
    public static final String MOD_ID = "new_collisiondamage";

    private static final DeferredRegister<@NotNull MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);

    public static final Supplier<MobEffect> COLLISION_DAMAGE =
            EFFECTS.register("collision_damage", CollisionDamageEffect::new);

    public NewCollisionDamageMod(IEventBus modEventBus, ModContainer modContainer) {
        EFFECTS.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        NeoForge.EVENT_BUS.register(new CollisionEventHandler());

        modEventBus.addListener(this::registerPayloads);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(
                SpeedSyncPayload.TYPE,
                SpeedSyncPayload.STREAM_CODEC,
                new SpeedSyncPayload.Handler()
        );
    }
}