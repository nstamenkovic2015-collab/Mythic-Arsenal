package com.mythicarsenal;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** All the weapon effects. Everything here runs on the server. */
public final class Abilities {

    private Abilities() {}

    // =================================================================== on-hit effects

    public static InteractionResult onAttack(Player player, Level world, InteractionHand hand, Entity entity, EntityHitResult hit) {
        if (world.isClientSide() || hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(entity instanceof LivingEntity target) || !(world instanceof ServerLevel level)) return InteractionResult.PASS;
        if (player.getAttackStrengthScale(0.5f) < 0.9f) return InteractionResult.PASS;   // only full-power hits
        ItemStack stack = player.getMainHandItem();
        if (stack.is(ModItems.STORMBREAKER)) chainLightning(level, player, target);
        else if (stack.is(ModItems.VOIDREAPER)) soulHarvest(level, player, target);
        else if (stack.is(ModItems.PHOENIX_EDGE)) phoenixFlame(level, player, target);
        return InteractionResult.PASS;
    }

    private static Vec3 mid(Entity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0);
    }

    private static List<LivingEntity> enemiesNear(ServerLevel level, Vec3 c, double r, Player owner) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r),
                e -> e != owner && e.isAlive() && e.position().distanceTo(c) <= r);
    }

    private static void launch(Entity e, Vec3 from, double strength, double up) {
        Vec3 d = e.position().subtract(from);
        Vec3 flat = new Vec3(d.x, 0, d.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0.01, 0, 0);
        flat = flat.normalize().scale(strength);
        e.setDeltaMovement(e.getDeltaMovement().add(flat.x, up, flat.z));
        e.hurtMarked = true;
    }

    /** Stormbreaker hit: lightning arcs to up to 3 nearby enemies. */
    private static void chainLightning(ServerLevel level, Player player, LivingEntity target) {
        Vec3 from = mid(target);
        Fx.burst(level, ParticleTypes.ELECTRIC_SPARK, from, 25, 0.4, 0.3);
        int hits = 0;
        LivingEntity last = target;
        for (LivingEntity e : enemiesNear(level, from, 6, player)) {
            if (e == target) continue;
            Fx.arc(level, ParticleTypes.ELECTRIC_SPARK, mid(last), mid(e));
            Fx.arc(level, ParticleTypes.END_ROD, mid(last), mid(e));
            e.hurtServer(level, level.damageSources().playerAttack(player), 5.0f);
            Fx.burst(level, ParticleTypes.ELECTRIC_SPARK, mid(e), 12, 0.3, 0.2);
            last = e;
            if (++hits >= 3) break;
        }
        Fx.sound(level, from, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.6f, 1.6f + level.random.nextFloat() * 0.3f);
        if (level.random.nextFloat() < 0.15f) visualLightning(level, target.position());
    }

    /** Voidreaper hit: steal life, wither, souls fly back to you. */
    private static void soulHarvest(ServerLevel level, Player player, LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 1));
        player.heal(3.0f);
        Fx.line(level, ParticleTypes.SOUL, mid(target), mid(player), 0.35);
        Fx.burst(level, ParticleTypes.SCULK_SOUL, mid(target), 10, 0.3, 0.05);
        Fx.burst(level, ParticleTypes.REVERSE_PORTAL, mid(target), 30, 0.4, 0.4);
        Fx.sound(level, mid(target), SoundEvents.WITHER_SHOOT, 0.35f, 1.7f);
    }

    /** Phoenix Edge hit: fire burst and ignition. */
    private static void phoenixFlame(ServerLevel level, Player player, LivingEntity target) {
        target.igniteForSeconds(5.0f);
        Vec3 c = mid(target);
        Fx.burst(level, ParticleTypes.FLAME, c, 30, 0.35, 0.12);
        Fx.burst(level, ParticleTypes.LAVA, c, 6, 0.3, 0.1);
        Fx.ring(level, ParticleTypes.FLAME, target.position().add(0, 0.1, 0), 1.2, 20);
        Fx.sound(level, c, SoundEvents.FIRECHARGE_USE, 0.6f, 1.3f);
    }

    private static void visualLightning(ServerLevel level, Vec3 at) {
        LightningBolt bolt = new LightningBolt(EntityType.LIGHTNING_BOLT, level);
        bolt.setPos(at);
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    // =================================================================== right-click abilities

    /** Stormbreaker: dash forward leaving a lightning trail, then a thunderclap where you land. */
    public static void thunderDash(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        player.setDeltaMovement(flat.x * 2.4, 0.35, flat.z * 2.4);
        player.hurtMarked = true;
        player.resetFallDistance();
        Fx.sound(level, player.position(), SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5f, 1.8f);
        Fx.burst(level, ParticleTypes.ELECTRIC_SPARK, mid(player), 40, 0.5, 0.4);

        int[] t = {0};
        Vec3[] last = {player.position()};
        Set<Integer> hitAlong = new HashSet<>();
        Fx.schedule(() -> {
            t[0]++;
            Vec3 now = player.position().add(0, 0.9, 0);
            Fx.arc(level, ParticleTypes.ELECTRIC_SPARK, last[0].add(0, 0.9, 0), now);
            Fx.line(level, ParticleTypes.END_ROD, last[0].add(0, 0.9, 0), now, 0.5);
            last[0] = player.position();
            player.resetFallDistance();
            for (LivingEntity e : enemiesNear(level, now, 1.8, player)) {       // anyone you dash through gets zapped
                if (hitAlong.add(e.getId())) {
                    e.hurtServer(level, level.damageSources().playerAttack(player), 4.0f);
                    Fx.burst(level, ParticleTypes.ELECTRIC_SPARK, mid(e), 15, 0.3, 0.3);
                }
            }
            if (t[0] < 8) return true;

            // THUNDERCLAP
            Vec3 c = player.position();
            visualLightning(level, c);
            Fx.burst(level, ParticleTypes.EXPLOSION, c.add(0, 0.5, 0), 3, 0.6, 0.0);
            Fx.burst(level, ParticleTypes.ELECTRIC_SPARK, c.add(0, 0.5, 0), 120, 1.6, 0.6);
            for (int r = 1; r <= 4; r++) Fx.ring(level, ParticleTypes.END_ROD, c.add(0, 0.15, 0), r, 12 * r);
            Fx.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.0f, 1.2f);
            for (LivingEntity e : enemiesNear(level, c, 4.5, player)) {
                e.hurtServer(level, level.damageSources().playerAttack(player), 8.0f);
                launch(e, c, 0.9, 0.7);
                Fx.arc(level, ParticleTypes.ELECTRIC_SPARK, c.add(0, 1, 0), mid(e));
            }
            return false;
        });
    }

    /** Voidreaper: a black hole that drags enemies in for 3 seconds, then detonates. */
    public static void singularity(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 c = player.pick(12.0, 0f, false).getLocation();
        if (c.distanceTo(eye) > 12) c = eye.add(player.getLookAngle().scale(12));
        Vec3 center = c.add(0, 1.0, 0);
        Fx.sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 1.0f, 0.5f);
        Fx.sound(level, center, SoundEvents.BEACON_DEACTIVATE, 1.0f, 0.6f);
        Fx.line(level, ParticleTypes.REVERSE_PORTAL, mid(player), center, 0.3);

        int duration = 60;
        int[] t = {0};
        Fx.schedule(() -> {
            t[0]++;
            double spin = t[0] * 0.35;
            // swirling accretion disk
            for (int arm = 0; arm < 3; arm++) {
                for (int k = 0; k < 6; k++) {
                    double r = 0.6 + k * 0.55;
                    double a = spin + arm * (Math.PI * 2 / 3) + k * 0.45;
                    level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x + Math.cos(a) * r,
                            center.y + Math.sin(spin + k) * 0.15, center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                    if (k % 2 == 0) level.sendParticles(ParticleTypes.WITCH, center.x + Math.cos(a) * r,
                            center.y, center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
            level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 4, 0.15, 0.15, 0.15, 0.0);
            level.sendParticles(ParticleTypes.PORTAL, center.x, center.y, center.z, 12, 2.5, 1.5, 2.5, -1.0);

            for (LivingEntity e : enemiesNear(level, center, 9, player)) {
                Vec3 pull = center.subtract(mid(e));
                double dist = Math.max(0.6, pull.length());
                Vec3 v = pull.normalize().scale(Math.min(0.32, 1.2 / dist));
                e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(v));
                e.hurtMarked = true;
                if (t[0] % 10 == 0 && dist < 3) e.hurtServer(level, level.damageSources().indirectMagic(player, player), 2.0f);
            }
            if (t[0] % 20 == 0) Fx.sound(level, center, SoundEvents.ENDERMAN_TELEPORT, 0.6f, 0.4f + t[0] / 120f);
            if (t[0] < duration) return true;

            // DETONATION
            Fx.burst(level, ParticleTypes.EXPLOSION_EMITTER, center, 1, 0, 0);
            Fx.burst(level, ParticleTypes.REVERSE_PORTAL, center, 250, 2.5, 1.2);
            Fx.burst(level, ParticleTypes.SCULK_SOUL, center, 30, 1.5, 0.2);
            for (int r = 1; r <= 5; r++) Fx.ring(level, ParticleTypes.WITCH, center, r, 14 * r);
            Fx.sound(level, center, SoundEvents.WARDEN_SONIC_BOOM, 1.2f, 0.8f);
            for (LivingEntity e : enemiesNear(level, center, 6, player)) {
                e.hurtServer(level, level.damageSources().indirectMagic(player, player), 10.0f);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                launch(e, center, 1.4, 0.8);
            }
            return false;
        });
    }

    /** Phoenix Edge: rise on wings of fire while a ring of flame blasts outward. */
    public static void infernoNova(ServerLevel level, Player player) {
        Vec3 c = player.position();
        player.setDeltaMovement(player.getDeltaMovement().x, 0.9, player.getDeltaMovement().z);
        player.hurtMarked = true;
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        player.clearFire();
        Fx.sound(level, c, SoundEvents.BLAZE_SHOOT, 1.0f, 0.6f);
        Fx.sound(level, c, SoundEvents.TOTEM_USE, 0.5f, 1.6f);
        Fx.burst(level, ParticleTypes.FLAME, c.add(0, 0.5, 0), 80, 0.6, 0.25);

        int[] t = {0};
        Set<Integer> burned = new HashSet<>();
        Fx.schedule(() -> {
            t[0]++;
            double radius = 0.5 + t[0] * 0.45;
            Vec3 ground = c.add(0, 0.15, 0);
            Fx.ring(level, ParticleTypes.FLAME, ground, radius, (int) (radius * 14));
            Fx.ring(level, ParticleTypes.SMALL_FLAME, ground.add(0, 0.6, 0), radius, (int) (radius * 7));
            if (t[0] % 3 == 0) Fx.ring(level, ParticleTypes.LAVA, ground, radius, (int) (radius * 2));
            // phoenix wings behind the player while rising
            if (t[0] <= 12) {
                Vec3 back = player.getLookAngle().multiply(-1, 0, -1).normalize().scale(0.4);
                Vec3 side = new Vec3(-back.z, 0, back.x).normalize();
                Vec3 base = player.position().add(back).add(0, 1.3, 0);
                for (int w = -1; w <= 1; w += 2) {
                    for (int k = 1; k <= 6; k++) {
                        Vec3 p = base.add(side.scale(w * k * 0.35)).add(0, Math.sin(k * 0.5 + t[0] * 0.6) * 0.25 + k * 0.08, 0);
                        level.sendParticles(k > 4 ? ParticleTypes.SMALL_FLAME : ParticleTypes.FLAME, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
            }
            for (LivingEntity e : enemiesNear(level, c, radius + 0.8, player)) {
                if (burned.add(e.getId())) {
                    e.hurtServer(level, level.damageSources().playerAttack(player), 7.0f);
                    e.igniteForSeconds(6.0f);
                    launch(e, c, 1.1, 0.5);
                    Fx.burst(level, ParticleTypes.FLAME, mid(e), 25, 0.3, 0.1);
                }
            }
            if (t[0] % 4 == 0) Fx.sound(level, c, SoundEvents.FIRECHARGE_USE, 0.5f, 0.7f + t[0] * 0.03f);
            return t[0] < 20;
        });
    }
}
