package dev.mango.slash;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Short-lived textured arc meshes: at most 4 at once, about 100 quads each. */
public final class Effects {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("mangoslash", "textures/effect/slash_arc.png");
	private static final long LIFE_NANOS = 320_000_000L;
	private static final int SEGMENTS = 24;
	private static final Deque<Slash> ACTIVE = new ArrayDeque<>();
	private static boolean flip;

	private record Slash(long start, Vec3 center, Vec3 forward, Vec3 right, Vec3 up, String style, int color, int core, double direction) {
	}

	public static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(Effects::render);
	}

	public static void spawn() {
		Minecraft mc = Minecraft.getInstance();
		Config config = MangoClient.config;
		if (!config.enabled || mc.player == null || mc.level == null) return;

		Vec3 forward = mc.player.getLookAngle();
		double yaw = Math.toRadians(mc.player.getYRot());
		Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
		Vec3 up = right.cross(forward);
		Vec3 center = mc.player.getEyePosition().add(forward.scale(0.9)).add(up.scale(-0.35));

		while (ACTIVE.size() >= 4) ACTIVE.removeFirst();
		ACTIVE.add(new Slash(System.nanoTime(), center, forward, right, up, config.style, config.color, config.coreColor, flip ? 1.0 : -1.0));
		flip = !flip;

		if (config.particles) {
			for (int i = -3; i <= 3; i++) {
				double a = Math.toRadians(i * 20.0);
				Vec3 p = point(center, forward, right, up, a, 2.0, 0.25);
				mc.level.addParticle(new DustParticleOptions(config.color, 0.6F), p.x, p.y, p.z, 0.0, 0.0, 0.0);
			}
		}
	}

	/** Angle 0 is straight ahead; positive angles go right. tilt leans the arc. */
	private static Vec3 point(Vec3 c, Vec3 f, Vec3 r, Vec3 u, double angle, double radius, double tilt) {
		double side = Math.sin(angle) * radius;
		return c.add(f.scale(Math.cos(angle) * radius)).add(r.scale(side)).add(u.scale(side * tilt));
	}

	private static void render(LevelRenderContext context) {
		if (ACTIVE.isEmpty()) return;
		long now = System.nanoTime();
		ACTIVE.removeIf(s -> now - s.start() > LIFE_NANOS);
		if (ACTIVE.isEmpty()) return;

		Vec3 camera = context.levelState().cameraRenderState.pos;
		PoseStack poseStack = context.poseStack();
		for (Slash slash : ACTIVE) {
			float t = (now - slash.start()) / (float) LIFE_NANOS;
			poseStack.pushPose();
			poseStack.translate(slash.center().x - camera.x, slash.center().y - camera.y, slash.center().z - camera.z);
			context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.armorCutoutNoCull(TEXTURE),
					(pose, buffer) -> mesh(pose, buffer, slash, t));
			poseStack.popPose();
		}
	}

	private static void mesh(PoseStack.Pose pose, VertexConsumer buffer, Slash s, float t) {
		switch (s.style()) {
			case "cross" -> {
				arc(pose, buffer, s, t, 0.55, 1.0);
				arc(pose, buffer, s, t, -0.55, -1.0);
			}
			case "thrust" -> thrust(pose, buffer, s, t);
			default -> arc(pose, buffer, s, t, 0.25 * s.direction(), s.direction());
		}
	}

	private static void arc(PoseStack.Pose pose, VertexConsumer buffer, Slash s, float t, double tilt, double direction) {
		double head = Math.min(1.0, t / 0.55);
		double tail = Math.max(0.0, (t - 0.35) / 0.65);
		if (head - tail < 0.02) return;
		double thickness = 1.0 - tail * 0.6;
		for (int layer = 0; layer < 2; layer++) {
			int color = layer == 0 ? s.color() : s.core();
			double outer = layer == 0 ? 2.5 : 2.42;
			double width = (layer == 0 ? 0.95 : 0.45) * thickness;
			double lift = layer * 0.012;
			for (int i = 0; i < SEGMENTS; i++) {
				double u0 = i / (double) SEGMENTS;
				double u1 = (i + 1) / (double) SEGMENTS;
				double a0 = angle(tail + (head - tail) * u0, direction);
				double a1 = angle(tail + (head - tail) * u1, direction);
				vertex(pose, buffer, s, a0, outer - width, tilt, lift, color, u0, 0);
				vertex(pose, buffer, s, a1, outer - width, tilt, lift, color, u1, 0);
				vertex(pose, buffer, s, a1, outer, tilt, lift, color, u1, 1);
				vertex(pose, buffer, s, a0, outer, tilt, lift, color, u0, 1);
			}
		}
	}

	private static double angle(double progress, double direction) {
		return direction * Math.toRadians(-105.0 + 210.0 * progress);
	}

	private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Slash s, double angle, double radius,
			double tilt, double lift, int color, double u, double v) {
		Vec3 p = point(Vec3.ZERO, s.forward(), s.right(), s.up(), angle, radius, tilt).add(s.up().scale(lift));
		put(pose, buffer, p, color, (float) u, (float) v);
	}

	private static void thrust(PoseStack.Pose pose, VertexConsumer buffer, Slash s, float t) {
		double reach = 0.5 + Math.min(1.0, t / 0.4) * 3.0;
		double half = 0.35 * (1.0 - t);
		for (Vec3 side : new Vec3[] {s.right(), s.up()}) {
			Vec3 near = s.forward().scale(0.3);
			Vec3 far = s.forward().scale(reach);
			put(pose, buffer, near.add(side.scale(-half)), s.color(), 0, 0);
			put(pose, buffer, far.add(side.scale(-half)), s.color(), 1, 0);
			put(pose, buffer, far.add(side.scale(half)), s.color(), 1, 1);
			put(pose, buffer, near.add(side.scale(half)), s.color(), 0, 1);
		}
	}

	private static void put(PoseStack.Pose pose, VertexConsumer buffer, Vec3 p, int rgb, float u, float v) {
		buffer.addVertex(pose, (float) p.x, (float) p.y, (float) p.z)
				.setColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255)
				.setUv(u, v)
				.setOverlay(OverlayTexture.NO_OVERLAY)
				.setLight(LightCoordsUtil.FULL_BRIGHT)
				.setNormal(pose, 0.0F, 1.0F, 0.0F);
	}
}
