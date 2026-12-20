package org.nanosite.robotarm.common;

import static java.lang.Math.atan2;
import static java.lang.Math.cos;
import static java.lang.Math.hypot;
import static java.lang.Math.max;
import static java.lang.Math.round;
import static java.lang.Math.sin;

import java.util.ArrayList;
import java.util.List;

/**
 * Smooth movement on an arc around the robot's base, with soft start and soft stop.
 *
 * Base angle, distance from the base and height are interpolated independently, so the
 * gripper moves on a circular arc around the base when changing the direction and on a
 * straight line when moving up/down. The progress along the path follows a quintic
 * smootherstep profile: speed and acceleration are zero at start and end.
 *
 * Optionally, sideways movements are lifted to an arc: the height gets an additional
 * parabolic bump, proportional to the horizontal distance. Vertical movements are not affected.
 */
public class SmoothArcMotion implements IMotionStrategy {

	/** Time per waypoint (ms), matches the 50 Hz servo update rate. */
	private final int stepMS;

	/** Height of the arc's bump relative to the horizontal distance (0 = no lift). */
	private final double liftRatio;

	public SmoothArcMotion() {
		this(20, 0.0);
	}

	public SmoothArcMotion(int stepMS, double liftRatio) {
		this.stepMS = stepMS;
		this.liftRatio = liftRatio;
	}

	@Override
	public List<Waypoint> plan(Pose from, Pose to, int t) {
		int n = max(1, (int)round(t / (double)stepMS));

		double phi0 = atan2(from.y, from.x), phi1 = atan2(to.y, to.x);
		double r0 = hypot(from.x, from.y), r1 = hypot(to.x, to.y);
		double lift = liftRatio * hypot(to.x - from.x, to.y - from.y);

		List<Waypoint> result = new ArrayList<Waypoint>(n);
		int tUsed = 0;
		for (int i = 1; i <= n; i++) {
			Pose p;
			if (i == n) {
				p = to;
			} else {
				double s = ease(i / (double)n);
				double phi = lerp(phi0, phi1, s);
				double r = lerp(r0, r1, s);
				p = new Pose(r * cos(phi), r * sin(phi), lerp(from.z, to.z, s) + lift * 4 * s * (1 - s),
						lerp(from.aa, to.aa, s), lerp(from.rot, to.rot, s));
			}
			// distribute rounding remainder so that the total time is exactly t
			int ti = (int)round(i * t / (double)n) - tUsed;
			tUsed += ti;
			result.add(new Waypoint(p, ti));
		}
		return result;
	}

	/** Quintic smootherstep: 0 -> 1 with zero speed and acceleration at both ends. */
	static double ease(double u) {
		return u * u * u * (u * (u * 6 - 15) + 10);
	}

	private static double lerp(double a, double b, double s) {
		return a + (b - a) * s;
	}
}
