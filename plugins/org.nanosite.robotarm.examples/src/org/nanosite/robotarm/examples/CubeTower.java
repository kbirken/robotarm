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

	/** Pause to let the arm settle after a movement, scaled by settleFactor. */
	private void settle(int millisec) {
		robot.delay((int)Math.round(millisec * settleFactor));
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
//		if (! fetch(middle, 1, false)) return;
		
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


	// x, y, z, rot, aa
	final int[] left =		{ 132, 94, 10,	-28, 90 };
	final int[] middle =	{ 142, 0, 12,		0, 90 };
	final int[] right =		{ 130, -83, 8,	28, 90 };

	// per-height corrections {dx, dy} for h=1..3
	final int[][] leftCorr =	{ {0, 0}, {2, 0}, {4, 0} };
	final int[][] middleCorr =	{ {0, 0}, {0, 0}, {0, 0} };
	final int[][] rightCorr =	{ {0, 0}, {5, -2}, {6, 0} };

	final int zHigh = 50;

	final int grabOpen = 31;	// fully open, more clearance around the cube
	final int grabClosed = 16;
	
	final int dCube = 23;
	
	private boolean fetch(int[] pos, int h, boolean fetch) {
		int[] corr = (pos == left ? leftCorr : pos == right ? rightCorr : middleCorr)[h-1];
		int x = pos[0] + corr[0];
		int y = pos[1] + corr[1];
		int z = pos[2] + (h-1)*dCube;
		if (!fetch) z = z + 3;

		if (! robot.move(x, y, z+zHigh, pos[4], pos[3], 1000)) return false;
		settle(1000);

		if (fetch)
			robot.grab(grabOpen);

		if (! robot.move(x, y, z, pos[4], pos[3], 500)) return false;
		settle(1000);
		
		System.out.println("*** at h=" + h + "\n");
		
		if (fetch)
			robot.grab(grabClosed);
		else
			robot.grab(grabOpen);
		settle(500);

		if (! robot.move(x, y, z+zHigh, pos[4], pos[3], 1000)) return false;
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
