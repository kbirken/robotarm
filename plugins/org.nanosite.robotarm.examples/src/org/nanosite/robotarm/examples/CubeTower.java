package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.common.IRobotArmPosControl;

public class CubeTower {

	private IRobotArmPosControl robot = null;

	/** Scale factor for settle pauses after movements (1.0 = original timing). */
	private final double settleFactor;

	public CubeTower (IRobotArmPosControl robot) {
		this(robot, 1.0);
	}

	public CubeTower (IRobotArmPosControl robot, double settleFactor) {
		this.robot = robot;
		this.settleFactor = settleFactor;
	}

	/** If set, the demo stops at each grip and release position to let the user correct it. */
	private TeachDialog teach = null;

	public void setTeachMode(boolean on) {
		teach = on ? new TeachDialog(robot) : null;
	}

	/** Pause to let the arm settle after a movement, scaled by settleFactor. */
	private void settle(int millisec) {
		robot.delay((int)Math.round(millisec * settleFactor));
	}

	/** Only the first step: take the top cube from the left tower and put it on the right position. */
	public void runFirstStep() {
		robot.delay(500);
		toNeutral();
		robot.grab(20);
		if (! fetch(left, 3, true)) return;
		if (! fetch(right, 1, false)) return;
		robot.grab(grabOpen);
		toNeutral();
	}

	public void run() {
//while(true) {
		robot.delay(500);
		
		toNeutral();
		robot.grab(20);

		
		if (! fetch(left, 3, true)) return;
		if (! fetch(right, 1, false)) return;

		if (! fetch(left, 2, true)) return;
		show();
		if (! fetch(right, 2, false)) return;

		if (! fetch(left, 1, true)) return;
		if (! fetch(right, 3, false)) return;

	
		if (! fetch(right, 3, true)) return;
		show();
		if (! fetch(left, 1, false)) return;

		if (! fetch(right, 2, true)) return;
		if (! fetch(left, 2, false)) return;

		if (! fetch(right, 1, true)) return;
		if (! fetch(left, 3, false)) return;


		
		//		show();
//		if (! fetch(middle, 1, false)) return;	// middle position removed
		
//		if (! fetchLeft(1, true)) return;
//		if (! fetchRight(2, false)) return;
		
		robot.grab(grabOpen);
		
//		// move slightly up after release
//		if (! robot.move(dx, 0, 160, 82, 90, 500)) return;
//		robot.delay(1000);

//		robot.grip(7);
//		System.out.println("Tool grabbed.");
		toNeutral();
		robot.delay(500);
//}

	}


	/** Edge length of the cubes (mm). */
	public static final double CUBE_SIZE = 20.0;

	// tower positions: center of the lowest cube, 5 mm from the board edges (measured 2026-12-20:
	// front edge x=145.5, left edge y=93.5, right edge y=-100.5); the wrist rotation
	// compensates the base rotation, so that the jaws are parallel to the board edges
	// x, y, z, rot, aa
	// tower positions: center of the lowest cube, 5 mm from the board edges (measured 2026-12-20:
	// front edge x=145.5, left edge y=93.5, right edge y=-100.5); used for the simulation and PositionUI
	// x, y, z, rot, aa
	public static final double[] LEFT =	{ 130.5, 78.5, CUBE_SIZE / 2,	-32, 93 };
	public static final double[] RIGHT =	{ 130.5, -85.5, CUBE_SIZE / 2,	28, 91 };

	// Taught grip points {x, y, z, rot, aa} for h=1..3, found with PositionUI (2026-12-20).
	// The real arm does not move exactly vertically in model coordinates, so the grip points differ
	// from the geometric tower position; h=2 is interpolated.
	// Converted by calculation on 2026-12-21 for GeometryAL5D.ULNA_TUBE_ANGLE = 2.5, so that the arm
	// reaches the same physical points as when taught (old values in comments); to be taught again.
	final double[][] leftGrip = {
		{ 134.2, 80.7, 16.9, -32, 93 },	// was 130.5, 78.5, 10
		{ 132.2, 80.5, 30.3, -33, 93 },	// was 129.0, 78.5, 23
		{ 130.2, 80.2, 43.5, -34, 93 },	// was 127.5, 78.5, 36; taught in teach mode, lowered by 8 mm (camera: jaws held only the upper half)
	};
	final double[][] rightGrip = {
		{ 117.4, -82.2, 7.1, 28, 92 },	// was 113.5, -79.5, 0.5; taught in teach mode, then 3 mm back and 1.5 mm up (camera)
		{ 125.0, -85.6, 31.8, 28, 91.5 },	// was 122.0, -83.5, 24.5
		{ 129.6, -88.9, 57.8, 28, 91 },	// was 127.5, -87.5, 50
	};

	// offset {dx, dy} of the point zHigh above a grip point, which is physically above the tower
	// (converted like the grip points, was { 9, 7 } and { 10, -7 })
	final double[] leftAboveOffset = { 7, 6 };
	final double[] rightAboveOffset = { 8, -6 };

	final double zHigh = 50;

	/** Pause before releasing a cube, so that the arm has stopped swinging (ms). */
	final int releasePause = 800;

	/** Height above the grip point when releasing a cube (mm). */
	final double releaseHeight = 0;

	final int grabOpen = 31;	// fully open, more clearance around the cube
	// slightly less than the cube size; same value as used for teaching the positions with PositionUI
	final int grabClosed = 16;

	final double[] left = LEFT;
	final double[] right = RIGHT;

	private boolean fetch(double[] tower, int h, boolean fetch) {
		double[] g = (tower == left ? leftGrip : rightGrip)[h-1];
		double[] off = tower == left ? leftAboveOffset : rightAboveOffset;
		double x = g[0], y = g[1], z = g[2];
		if (!fetch) z = z + releaseHeight;
		double rot = g[3], aa = g[4];

		// above the tower
		if (! robot.move(x + off[0], y + off[1], z+zHigh, aa, rot, 1000)) return false;
		settle(1000);

		if (fetch)
			robot.grab(grabOpen);

		// lower slowly, the arm swings less
		if (! robot.move(x, y, z, aa, rot, 800)) return false;
		settle(1000);
		
		System.out.println("*** at h=" + h + "\n");

		if (teach != null) {
			String what = (fetch ? "Greifen " : "Ablegen ") + (tower == left ? "links" : "rechts") + " h" + h;
			double[] p = teach.adjust(what, new double[] { x, y, z, aa, rot });
			x = p[0];
			y = p[1];
			z = p[2];
		}
		
		if (fetch) {
			robot.grab(grabClosed);
		} else {
			// let the arm come to rest before releasing the cube
			robot.delay(releasePause);
			robot.grab(grabOpen);
		}
		settle(500);

		if (! robot.move(x + off[0], y + off[1], z+zHigh, aa, rot, 1000)) return false;
		settle(2000);

		return true;
	}
	
	private boolean show() {
		if (!robot.move(120, 0, 280, -45, 0, 1000)) return false;
		System.out.println("*** show\n");
		robot.delay(2000);
		return true;
	}

	private void toNeutral() {
		if (! robot.move(200, 0, 180, 45, 0, 2000))
			return;

//		ssc32.delay(1000);
	}

}
