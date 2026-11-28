package com.mythicarsenal;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Server-side effect helpers + a tiny scheduler for multi-tick abilities. */
public final class Fx {

    private Fx() {}

    /** Runs every server tick until it returns false. */
    public interface Task {
        boolean tick();
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Task> PENDING = new ArrayList<>();

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            TASKS.addAll(PENDING);
            PENDING.clear();
            TASKS.removeIf(t -> {
                try {
                    return !t.tick();
                } catch (Exception e) {
                    return true;
                }
            });
        });
    }

    public static void schedule(Task t) {
        PENDING.add(t);
    }

    /** Runs once after a delay. */
    public static void later(int ticks, Runnable r) {
        int[] left = {ticks};
        schedule(() -> {
            if (--left[0] > 0) return true;
            r.run();
            return false;
        });
    }

    public static void burst(ServerLevel l, ParticleOptions p, Vec3 at, int count, double spread, double speed) {
        l.sendParticles(p, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    public static void line(ServerLevel l, ParticleOptions p, Vec3 from, Vec3 to, double step) {
        Vec3 d = to.subtract(from);
        int n = Math.max(1, (int) (d.length() / step));
        for (int i = 0; i <= n; i++) {
            Vec3 at = from.add(d.scale(i / (double) n));
            l.sendParticles(p, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.0);
        }
    }

    /** A jagged lightning arc between two points. */
    public static void arc(ServerLevel l, ParticleOptions p, Vec3 from, Vec3 to) {
        Vec3 prev = from;
        int segs = 6;
        for (int i = 1; i <= segs; i++) {
            Vec3 next = from.add(to.subtract(from).scale(i / (double) segs));
            if (i < segs) next = next.add((l.random.nextDouble() - 0.5) * 0.6, (l.random.nextDouble() - 0.5) * 0.6,
                    (l.random.nextDouble() - 0.5) * 0.6);
            line(l, p, prev, next, 0.2);
            prev = next;
        }
    }

    public static void ring(ServerLevel l, ParticleOptions p, Vec3 c, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            l.sendParticles(p, c.x + Math.cos(a) * radius, c.y, c.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
        }
    }

    public static void sound(ServerLevel l, Vec3 at, SoundEvent s, float volume, float pitch) {
        l.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch);
    }
}
