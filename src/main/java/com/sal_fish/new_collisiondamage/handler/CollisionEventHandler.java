package com.sal_fish.new_collisiondamage.handler;

import com.sal_fish.new_collisiondamage.config.Config;
import com.sal_fish.new_collisiondamage.NewCollisionDamageMod;
import com.sal_fish.new_collisiondamage.network.PacketHandler;
import com.sal_fish.new_collisiondamage.network.SpeedSyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Objects;

public class CollisionEventHandler {
    private static final double RADIUS = 1.0;
    public static final String SPEED_KEY = "new_collisiondamage.speed";

    @SubscribeEvent
    public void onEntityTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.hasEffect(NewCollisionDamageMod.COLLISION_DAMAGE.get())) return;
        if (entity.level().isClientSide) return;
        if (entity instanceof Player player && player.isSpectator()) return;

        double speed = entity.getPersistentData().getDouble(SPEED_KEY);
        double minSpeed = Config.MIN_SPEED_TO_DAMAGE.get();
        if (speed <= minSpeed) return;

        double softBreak = Config.SOFT_BREAK_SPEED.get();
        double hardBreak = Config.HARD_BREAK_SPEED.get();
        double invincible = Config.INVINCIBLE_SPEED.get();

        // 无敌状态
        if (speed >= invincible) {
            entity.invulnerableTime = 20;
        }

        // 方块破坏
        if (speed >= softBreak) {
            breakBlocksInFront(entity, speed, softBreak, hardBreak);
        }

        // 碰撞伤害 + 击退
        for (Entity target : entity.level().getEntitiesOfClass(
                LivingEntity.class,
                entity.getBoundingBox().inflate(RADIUS),
                e -> e != entity && e.isAlive())) {

            int level = Objects.requireNonNull(entity.getEffect(NewCollisionDamageMod.COLLISION_DAMAGE.get())).getAmplifier() + 1;
            double multiplier = Config.DAMAGE_MULTIPLIER.get();
            double damage = multiplier * speed * level;
            target.hurt(entity.damageSources().mobAttack(entity), (float) damage);

            double knockbackStrength = 0.5;
            double dx = target.getX() - entity.getX();
            double dz = target.getZ() - entity.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 0.01) {
                Vec3 curMotion = target.getDeltaMovement();
                target.setDeltaMovement(
                        curMotion.x + (dx / dist) * knockbackStrength,
                        curMotion.y,
                        curMotion.z + (dz / dist) * knockbackStrength
                );
            }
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

        // 碰撞箱向移动方向扩张0.5格
        double expandX = dirX * 0.5;
        double expandZ = dirZ * 0.5;
        var box = entity.getBoundingBox().expandTowards(expandX, 0, expandZ);

        int minX = (int) Math.floor(box.minX);
        int minY = (int) Math.floor(box.minY);
        int minZ = (int) Math.floor(box.minZ);
        int maxX = (int) Math.floor(box.maxX);
        int maxY = (int) Math.floor(box.maxY);
        int maxZ = (int) Math.floor(box.maxZ);

        var level = entity.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;

                    if (speed >= hardThreshold && isHardBlock(state)) {
                        level.destroyBlock(pos, true);
                    } else if (speed >= softThreshold && isSoftBlock(state)) {
                        level.destroyBlock(pos, true);
                    }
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

    // HUD（客户端）
    @OnlyIn(Dist.CLIENT)
    @SubscribeEvent
    public void onRenderGameOverlay(RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.hasEffect(NewCollisionDamageMod.COLLISION_DAMAGE.get()))
            return;

        double speed = calculateSpeed(mc.player);
        if (speed <= 0.0) return;

        mc.player.getPersistentData().putDouble(SPEED_KEY, speed);
        PacketHandler.INSTANCE.sendToServer(new SpeedSyncPacket(speed));

        int color = getSpeedColor(speed);
        Component text = Component.translatable("hud.new_collisiondamage.speed",
                String.format("%.2f", speed));
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 10;
        int y = mc.getWindow().getGuiScaledHeight() - 49;
        event.getGuiGraphics().drawString(mc.font, text, x, y, color);
    }

    private static int getSpeedColor(double speed) {
        double soft = Config.SOFT_BREAK_SPEED.get();
        double hard = Config.HARD_BREAK_SPEED.get();
        double invincible = Config.INVINCIBLE_SPEED.get();
        if (speed >= invincible) return 0xFF5555;
        if (speed >= hard) return 0xFFAA00;
        if (speed >= soft) return 0xFFFF55;
        return 0xFFFFFF;
    }

    private static double calculateSpeed(LivingEntity entity) {
        double dx = entity.getX() - entity.xOld;
        double dy = entity.getY() - entity.yOld;
        double dz = entity.getZ() - entity.zOld;
        return Math.sqrt(dx * dx + dy * dy + dz * dz) * 20.0;
    }
}