package com.sal_fish.new_collisiondamage.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue MIN_SPEED_TO_DAMAGE;
    public static final ModConfigSpec.DoubleValue SOFT_BREAK_SPEED;
    public static final ModConfigSpec.DoubleValue HARD_BREAK_SPEED;
    public static final ModConfigSpec.DoubleValue INVINCIBLE_SPEED;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("碰撞伤害模组配置 / Collision Damage Mod Configuration");
        builder.push("general");

        DAMAGE_MULTIPLIER = builder
                .comment("伤害倍率 (damage = multiplier * speed * effect_level) / Damage multiplier")
                .defineInRange("damageMultiplier", 0.1, 0.0, Double.MAX_VALUE);

        MIN_SPEED_TO_DAMAGE = builder
                .comment("造成伤害的最低速度 / Minimum speed to deal damage")
                .defineInRange("minSpeedToDamage", 5.0, 0.0, Double.MAX_VALUE);

        builder.pop();

        builder.push("thresholds");

        SOFT_BREAK_SPEED = builder
                .comment("破坏软方块所需速度 (泥土、沙子、木头等) / Speed to break soft blocks (dirt, sand, wood, etc.)")
                .defineInRange("softBreakSpeed", 10.0, 0.0, Double.MAX_VALUE);

        HARD_BREAK_SPEED = builder
                .comment("破坏硬方块所需速度 (石头、矿物等) / Speed to break hard blocks (stone, ores, etc.)")
                .defineInRange("hardBreakSpeed", 15.0, 0.0, Double.MAX_VALUE);

        INVINCIBLE_SPEED = builder
                .comment("获得无敌状态所需速度 / Speed to become invincible")
                .defineInRange("invincibleSpeed", 20.0, 0.0, Double.MAX_VALUE);

        builder.pop();

        SPEC = builder.build();
    }
}