package dev.mango.slash;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;

public final class Effects {
	public static void spawn() {
		Minecraft mc = Minecraft.getInstance();
		Config config = MangoClient.config;
		if (!config.enabled || mc.player == null || mc.level == null) return;

		Vec3 eye = mc.player.getEyePosition();
		Vec3 forward = mc.player.getLookAngle();
		double yaw = Math.toRadians(mc.player.getYRot());
		Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
		Vec3 up = right.cross(forward);

		switch (config.style) {
			case "cross" -> {
				for (int i = -7; i <= 7; i++) {
					double t = i / 7.0;
					float size = (float) (1.1 - Math.abs(t) * 0.6);
					dot(eye, forward, right, up, 2.6, t * 1.3, t * 0.8 - 0.3, size);
					dot(eye, forward, right, up, 2.6, t * 1.3, -t * 0.8 - 0.3, size);
				}
			}
			case "thrust" -> {
				for (int i = 0; i < 24; i++) {
					double d = 1.5 + i * 0.18;
					double a = i * 0.9;
					double r = 0.35 * (1.0 - i / 26.0);
					dot(eye, forward, right, up, d, Math.cos(a) * r, Math.sin(a) * r - 0.35, 0.8F);
					if (i % 2 == 0) dot(eye, forward, right, up, d, 0.0, -0.35, 1.0F);
				}
			}
			default -> {
				for (int i = -10; i <= 10; i++) {
					double a = Math.toRadians(i * 7.0);
					float size = (float) (0.4 + 0.9 * Math.cos(a * 1.15));
					dot(eye, forward, right, up, 2.7 * Math.cos(a), 2.7 * Math.sin(a), 0.4 * Math.sin(a) - 0.45, size);
				}
			}
		}
	}

	private static void dot(Vec3 eye, Vec3 forward, Vec3 right, Vec3 up, double f, double r, double u, float size) {
		Vec3 p = eye.add(forward.scale(f)).add(right.scale(r)).add(up.scale(u));
		Minecraft.getInstance().level.addParticle(
				new DustParticleOptions(MangoClient.config.color, Math.max(0.3F, size)), p.x, p.y, p.z, 0.0, 0.0, 0.0);
	}
}
