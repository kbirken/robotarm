package org.nanosite.robotarm.common;

import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.sin;
import static java.lang.Math.toRadians;

/**
 * Geometric collision check for one arm configuration (joint angles as computed by
 * {@link InverseKinematics}).
 *
 * Forward kinematics yields the positions of elbow, wrist, gripper center and gripper tip
 * in the vertical plane of the arm (r = distance from base axis, z = height). Points along
 * the ulna and the hand are checked against
 * - the board (z = 0),
 * - the base (cylinder of BASE_WIDTH diameter and BASE_HEIGHT height),
 * - a sharply folded arm (ulna pointing steeply downwards, collides with humerus).
 *
 * Joint limits of the servos are checked separately by the physical layer
 * ({@link IRobotArmDirectControl#isReachable}).
 */
public class CollisionCheck {

	/** How far the gripper fingers reach beyond the gripper center (mm, estimated). */
	public static final double GRIPPER_TIP_EXTENSION = 5.0;

	/**
	 * Lowest allowed height of any arm point (mm, board surface = 0). The kinematic model is up to
	 * about 10 mm higher than the real arm (seen at the right tower with a cube in the gripper),
	 * hence the default of -10. Can be changed with -Drobot.minZ=... (e.g. lower for teaching).
	 */
	public static final double MIN_Z = Double.parseDouble(System.getProperty("robot.minZ", "-10"));

	/** Safety distance to the base cylinder (mm). */
	public static final double BASE_MARGIN = 10.0;

	/** Minimal ulna elevation b+c (degrees), same limit as in the physical mapper. */
	public static final double MIN_ULNA_ELEVATION = -50.0;

	private static final int SAMPLES_PER_SEGMENT = 5;

	/**
	 * @return null if the configuration is collision-free, otherwise a description of the problem
	 */
	public static String check(double b, double c, double d) {
		if (b + c < MIN_ULNA_ELEVATION)
			return String.format(java.util.Locale.ROOT, "arm folded too far (ulna elevation %.1f deg)", b + c);

		double s1 = GeometryAL5D.HUMERUS_LENGTH;
		double s2 = GeometryAL5D.ULNA_LENGTH;
		double s3 = GeometryAL5D.HAND_LENGTH + GRIPPER_TIP_EXTENSION;

		// elevation angles of the segments (0 = horizontal forward, 90 = straight up)
		double t1 = toRadians(b + 90);
		double t2 = toRadians(b + c);
		double t3 = toRadians(b + c + d);

		double rE = s1 * cos(t1), zE = GeometryAL5D.BASE_HEIGHT + s1 * sin(t1);
		double rW = rE + s2 * cos(t2), zW = zE + s2 * sin(t2);
		double rT = rW + s3 * cos(t3), zT = zW + s3 * sin(t3);

		String err = checkSegment("ulna", rE, zE, rW, zW);
		if (err == null)
			err = checkSegment("hand", rW, zW, rT, zT);
		return err;
	}

	private static String checkSegment(String name, double r0, double z0, double r1, double z1) {
		for (int i = 0; i <= SAMPLES_PER_SEGMENT; i++) {
			double s = i / (double)SAMPLES_PER_SEGMENT;
			double r = r0 + (r1 - r0) * s;
			double z = z0 + (z1 - z0) * s;
			if (z < MIN_Z)
				return String.format(java.util.Locale.ROOT, "%s hits the board (r=%.0f, z=%.0f)", name, r, z);
			if (abs(r) < GeometryAL5D.BASE_WIDTH / 2 + BASE_MARGIN && z < GeometryAL5D.BASE_HEIGHT + BASE_MARGIN)
				return String.format(java.util.Locale.ROOT, "%s hits the base (r=%.0f, z=%.0f)", name, r, z);
		}
		return null;
	}
}
