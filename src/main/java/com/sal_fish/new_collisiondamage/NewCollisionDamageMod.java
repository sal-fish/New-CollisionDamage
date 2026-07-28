package com.sal_fish.new_collisiondamage;

import com.sal_fish.new_collisiondamage.config.Config;
import com.sal_fish.new_collisiondamage.effect.CollisionDamageEffect;
import com.sal_fish.new_collisiondamage.handler.CollisionEventHandler;
import com.sal_fish.new_collisiondamage.network.PacketHandler;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(NewCollisionDamageMod.MOD_ID)
public class NewCollisionDamageMod {
    public static final String MOD_ID = "new_collisiondamage";

    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MOD_ID);

    public static final RegistryObject<MobEffect> COLLISION_DAMAGE =
            EFFECTS.register("collision_damage", CollisionDamageEffect::new);

    public NewCollisionDamageMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        EFFECTS.register(modBus);
        modBus.addListener(this::commonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        MinecraftForge.EVENT_BUS.register(new CollisionEventHandler());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        PacketHandler.register();
    }
}