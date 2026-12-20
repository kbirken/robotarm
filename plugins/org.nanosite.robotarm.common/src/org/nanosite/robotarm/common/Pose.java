package org.nanosite.robotarm.common;

/**
 * Cartesian pose of the gripper: position (mm), angle of attack and wrist rotation (degrees).
 */
public class Pose {
	public final double x, y, z, aa, rot;

	public Pose(double x, double y, double z, double aa, double rot) {
		this.x = x;
		this.y = y;
		this.z = z;
		this.aa = aa;
		this.rot = rot;
	}

	@Override
	public String toString() {
		return String.format(java.util.Locale.ROOT, "(x=%.1f, y=%.1f, z=%.1f, aa=%.1f, rot=%.1f)", x, y, z, aa, rot);
	}
}
