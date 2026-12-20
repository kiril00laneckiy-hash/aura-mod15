package com.example.aura;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/**
 * Client-side particle visuals: wings behind the back and shooting stars.
 * (Sky, moon, stars and fog are done by EnvironmentAttributeProbeMixin.)
 * Nothing here touches the camera, so there is no screen shake.
 */
public final class VisualFx {

	private VisualFx() {
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null || mc.isPaused() || p.isSpectator()) return;
		RandomSource r = p.getRandom();

		if (AuraClient.wings) wings(level, p, r);
		if (AuraClient.stars) shootingStar(level, p, r);
	}

	// Bat/angel-like wing outline in wing space (u = outwards, v = up), shoulder at (0, 0)
	private static final double[][] EDGE = {
			{1.75, 1.15}, {1.50, 0.25}, {1.00, -0.30}, {0.55, -0.60}, {0.08, -0.75}};
	/** Overall wing size. */
	private static final double WING_SCALE = 0.62;

	// scratch values for the current tick (the game ticks on one thread)
	private static double sRx, sRz, sFx, sFz, sY, sFlap;

	/**
	 * Wings drawn like a line drawing: a bone from the shoulder to every corner of the outline,
	 * plus the scalloped trailing edge - so it reads as a wing, not as a cloud of dots.
	 */
	private static void wings(ClientLevel level, LocalPlayer p, RandomSource r) {
		if (p.tickCount % 2 != 0) return;
		double yaw = Math.toRadians(p.yBodyRot);
		sFx = -Math.sin(yaw);
		sFz = Math.cos(yaw);
		sRx = -Math.cos(yaw);
		sRz = -Math.sin(yaw);
		sY = p.getY() + (p.isCrouching() ? 1.15 : 1.40);
		sFlap = Math.sin(p.tickCount * 0.15) * 0.30;

		for (int side = -1; side <= 1; side += 2) {
			// bones: shoulder -> every outline corner
			for (double[] e : EDGE) {
				line(level, p, side, 0, 0, e[0], e[1], 6, false);
			}
			// trailing edge
			for (int i = 0; i < EDGE.length - 1; i++) {
				line(level, p, side, EDGE[i][0], EDGE[i][1], EDGE[i + 1][0], EDGE[i + 1][1], 5, true);
			}
			// a few dark spots of membrane
			for (int i = 0; i < 4; i++) {
				int seg = r.nextInt(EDGE.length - 1);
				double r1 = Math.sqrt(r.nextDouble());
				double r2 = r.nextDouble();
				double u = r1 * (1 - r2) * EDGE[seg][0] + r1 * r2 * EDGE[seg + 1][0];
				double v = r1 * (1 - r2) * EDGE[seg][1] + r1 * r2 * EDGE[seg + 1][1];
				point(level, p, side, u, v, false);
			}
		}
	}

	private static void line(ClientLevel level, LocalPlayer p, int side,
			double u0, double v0, double u1, double v1, int steps, boolean purple) {
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			point(level, p, side, u0 + (u1 - u0) * t, v0 + (v1 - v0) * t, purple);
		}
	}

	private static void point(ClientLevel level, LocalPlayer p, int side, double u, double v, boolean purple) {
		u *= WING_SCALE;
		v *= WING_SCALE;
		// flap = rotation of the wing plane around the shoulder
		double cu = u * Math.cos(sFlap) - v * Math.sin(sFlap);
		double cv = u * Math.sin(sFlap) + v * Math.cos(sFlap);
		double back = 0.30 + 0.10 * cu;
		double x = p.getX() + sRx * side * (0.10 + cu) - sFx * back;
		double z = p.getZ() + sRz * side * (0.10 + cu) - sFz * back;
		double y = sY + cv;
		level.addParticle(purple ? ParticleTypes.WITCH : ParticleTypes.SQUID_INK, x, y, z, 0.0, 0.0, 0.0);
	}

	/** Every now and then a bright streak crosses the sky above the player. */
	private static void shootingStar(ClientLevel level, LocalPlayer p, RandomSource r) {
		if (r.nextInt(240) != 0) return;
		double ang = r.nextDouble() * Math.PI * 2.0;
		double d = 12.0 + r.nextDouble() * 10.0;
		double sx = p.getX() + Math.cos(ang) * d;
		double sz = p.getZ() + Math.sin(ang) * d;
		double sy = p.getY() + 18.0 + r.nextDouble() * 8.0;

		double dirAng = ang + Math.PI / 2.0 + (r.nextDouble() - 0.5);
		double dx = Math.cos(dirAng);
		double dz = Math.sin(dirAng);
		double dy = -0.35;

		for (int i = 0; i < 24; i++) {
			double t = i * 0.7;
			level.addParticle(ParticleTypes.END_ROD,
					sx + dx * t, sy + dy * t, sz + dz * t,
					dx * 0.35, dy * 0.35, dz * 0.35);
		}
	}
}
