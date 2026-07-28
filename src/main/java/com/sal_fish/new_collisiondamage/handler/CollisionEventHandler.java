package com.sal_fish.new_collisiondamage.handler;

import com.sal_fish.new_collisiondamage.NewCollisionDamageMod;
import com.sal_fish.new_collisiondamage.config.Config;
import com.sal_fish.new_collisiondamage.network.SpeedSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.List;
import java.util.Objects;

public class CollisionEventHandler {
    private static final double RADIUS = 1.0;
    public static final String SPEED_KEY = "new_collisiondamage.speed";

    @SubscribeEvent
    public void onEntityTick(EntityTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LivingEntity entity)) return;
        if (entity instanceof Player player && player.isSpectator()) return;

        if (!entity.hasEffect(getEffectHolder())) return;
        if (entity.level().isClientSide()) return;

        double speed = entity.getPersistentData().getDoubleOr(SPEED_KEY, 0.0);
        double minSpeed = Config.MIN_SPEED_TO_DAMAGE.get();
        if (speed <= minSpeed) return;

        // Collision damage
        List<LivingEntity> targets = entity.level().getEntities(
                EntityTypeTest.forClass(LivingEntity.class),
                entity.getBoundingBox().inflate(RADIUS),
                e -> e != entity && e.isAlive() && !(e instanceof Player player && player.isSpectator())
        );
        if (!targets.isEmpty()) {
            int level = Objects.requireNonNull(entity.getEffect(getEffectHolder())).getAmplifier() + 1;
            double multiplier = Config.DAMAGE_MULTIPLIER.get();
            double damage = multiplier * speed * level;
            float finalDamage = (float) damage;

            for (Entity target : targets) {
                if (target.level() instanceof ServerLevel serverLevel) {
                    target.hurtServer(serverLevel, entity.damageSources().mobAttack(entity), finalDamage);
                }
                double dx = target.getX() - entity.getX();
                double dz = target.getZ() - entity.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 0.01) {
                    double knockback = 0.5;
                    Vec3 curMotion = target.getDeltaMovement();
                    target.setDeltaMovement(
                            curMotion.x + (dx / dist) * knockback,
                            curMotion.y,
                            curMotion.z + (dz / dist) * knockback
                    );
                }
            }
        }

        // Block breaking + invincibility
        double softBreak = Config.SOFT_BREAK_SPEED.get();
        double hardBreak = Config.HARD_BREAK_SPEED.get();
        double invincible = Config.INVINCIBLE_SPEED.get();

        if (speed >= invincible) {
            entity.invulnerableTime = 20;
        }

        if (speed >= softBreak) {
            breakBlocksInFront(entity, speed, softBreak, hardBreak);
        }
    }

    private void breakBlocksInFront(LivingEntity entity, double speed, double softThreshold, double hardThreshold) {
        Vec3 motion = entity.getDeltaMovement();
        double dirX, dirZ;
        if (motion.horizontalDistanceSqr() > 0.0001) {
            double len = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            dirX = motion.x / len;
            dirZ = motion.z / len;
        } else {
            double rad = Math.toRadians(entity.getYRot());
            dirX = -Math.sin(rad);
            dirZ = Math.cos(rad);
        }

        double expandX = dirX * 0.5;
        double expandZ = dirZ * 0.5;
        var aabb = entity.getBoundingBox().expandTowards(expandX, 0, expandZ);

        int minX = (int) Math.floor(aabb.minX);
        int minY = (int) Math.floor(aabb.minY);
        int minZ = (int) Math.floor(aabb.minZ);
        int maxX = (int) Math.floor(aabb.maxX);
        int maxY = (int) Math.floor(aabb.maxY);
        int maxZ = (int) Math.floor(aabb.maxZ);

        var level = entity.level();
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        int broken = 0;
        final int MAX_BREAK_PER_TICK = 64;

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    mutablePos.set(x, y, z);
                    BlockState state = level.getBlockState(mutablePos);
                    if (state.isAir()) continue;

                    if (speed >= hardThreshold && isHardBlock(state)) {
                        level.destroyBlock(mutablePos, true, entity, 512);
                        broken++;
                    } else if (speed >= softThreshold && isSoftBlock(state)) {
                        level.destroyBlock(mutablePos, true, entity, 512);
                        broken++;
                    }

                    if (broken >= MAX_BREAK_PER_TICK) return;
                }
            }
        }
    }

    private static boolean isSoftBlock(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_SHOVEL) ||
                (!state.requiresCorrectToolForDrops() && !state.is(BlockTags.MINEABLE_WITH_PICKAXE));
    }

    private static boolean isHardBlock(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE);
    }

    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public void onRenderOverlay(RenderGuiLayerEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.player.isSpectator()) return;
        if (!mc.player.hasEffect(getEffectHolder())) return;

        double speed = calculateSpeed(mc.player);
        if (speed <= 0.0) return;

        mc.player.getPersistentData().putDouble(SPEED_KEY, speed);
        // 1.21.7: use player.connection.send instead of PacketDistributor.sendToServer
        mc.player.connection.send(new SpeedSyncPayload(speed).toVanillaServerbound());

        int color = getSpeedColor(speed);
        Component text = Component.translatable("hud.new_collisiondamage.speed",
                String.format("%.2f", speed));
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 10;
        int y = mc.getWindow().getGuiScaledHeight() - 49;
        event.getGuiGraphics().drawString(mc.font, text, x, y, color, true);
    }

    private static int getSpeedColor(double speed) {
        double soft = Config.SOFT_BREAK_SPEED.get();
        double hard = Config.HARD_BREAK_SPEED.get();
        double invincible = Config.INVINCIBLE_SPEED.get();
        if (speed >= invincible) return 0xFFFF5555;
        if (speed >= hard) return 0xFFFFAA00;
        if (speed >= soft) return 0xFFFFFF55;
        return 0xFFFFFFFF;
    }

    private static double calculateSpeed(LivingEntity entity) {
        double dx = entity.getX() - entity.xOld;
        double dy = entity.getY() - entity.yOld;
        double dz = entity.getZ() - entity.zOld;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
    }

    private static Holder<MobEffect> getEffectHolder() {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(NewCollisionDamageMod.COLLISION_DAMAGE.get());
    }
}