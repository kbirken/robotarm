package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.common.InverseKinematicsControl;
import org.nanosite.robotarm.common.SmoothArcMotion;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Pick a single cube from a given position, show it, and put it on the left front corner
 * (position of the left tower of the CubeTower demo).
 *
 * Usage: PickAndPlace <x> <y> [rot]  (cube center in robot coordinates, mm; wrist rotation in deg)
 */
public class PickAndPlace {

	private static final double Z_GRIP = CubeTower.CUBE_SIZE / 2;
	private static final double Z_HIGH = 50;

	/** The real arm drifts towards the base when moving up; offset of the point above, radially (mm). */
	private static final double ABOVE_RADIAL = 11;

	public static void main(String[] args) {
		double x = Double.parseDouble(args[0]);
		double y = Double.parseDouble(args[1]);
		double rot = args.length > 2 ? Double.parseDouble(args[2]) : -Math.toDegrees(Math.atan2(y, x));

		SerialConnection serial = new SerialConnection("/dev/cu.usbserial-FTF7AJ8S");
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		InverseKinematicsControl robot = new InverseKinematicsControl(
				RobotArmApplication.createRobotArmPhysical(serial, false), false);
		robot.setMotionStrategy(new SmoothArcMotion(20, 0.3));

		if (run(robot, x, y, rot))
			System.out.println("*** done");
		else
			System.out.println("*** aborted");
		robot.shutdown();
	}

	private static boolean run(InverseKinematicsControl robot, double x, double y, double rot) {
		double aa = 92;

		// neutral, open gripper
		if (!robot.move(200, 0, 180, 45, 0, 2000)) return false;
		robot.grab(31);

		// pick
		double[] above = above(x, y);
		if (!robot.move(above[0], above[1], Z_GRIP + Z_HIGH, aa, rot, 1500)) return false;
		robot.delay(300);
		if (!robot.move(x, y, Z_GRIP, aa, rot, 800)) return false;
		robot.delay(300);
		System.out.println("*** grip");
		robot.grab(16);
		robot.delay(200);
		if (!robot.move(above[0], above[1], Z_GRIP + Z_HIGH, aa, rot, 1000)) return false;

		// show
		if (!robot.move(120, 0, 280, -45, 0, 1500)) return false;
		System.out.println("*** show");
		robot.delay(2000);

		// place on the left front corner
		double[] l = CubeTower.LEFT;
		double[] la = above(l[0], l[1]);
		if (!robot.move(la[0], la[1], l[2] + Z_HIGH, l[4], l[3], 1500)) return false;
		robot.delay(300);
		if (!robot.move(l[0], l[1], l[2], l[4], l[3], 800)) return false;
		robot.delay(800);
		System.out.println("*** release");
		robot.grab(31);
		robot.delay(200);
		if (!robot.move(la[0], la[1], l[2] + Z_HIGH, l[4], l[3], 1000)) return false;
		return robot.move(200, 0, 180, 45, 0, 1500);
	}

	/** Point above a grip point, shifted radially to compensate the drift of the real arm. */
	private static double[] above(double x, double y) {
		double r = Math.hypot(x, y);
		return new double[] { x + x / r * ABOVE_RADIAL, y + y / r * ABOVE_RADIAL };
	}
}
