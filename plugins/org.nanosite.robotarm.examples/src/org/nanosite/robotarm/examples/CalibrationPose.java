package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.common.GeometryAL5D;
import org.nanosite.robotarm.common.IRobotArmDirectControl;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Moves the arm to one calibration pose (joint angles in degrees) and leaves it there for visual inspection.
 * Usage: CalibrationPose [step], step 1..4 (default 1).
 */
public class CalibrationPose {

	// base, humerus, ulna, hand, rot; "ulna" is the forearm tube here, which is what can be checked by eye
	private static final double[][] POSES = {
		{ 0,  0,   0, -90, 0 },	// 1: humerus straight up, ulna parallel to ground, hand straight down
		{ 0, 45, -45, -90, 0 },	// 2: humerus 45 deg backwards, ulna parallel to ground, hand straight down
		{ 0,  0,  90,   0, 0 },	// 3: humerus, ulna and hand straight up
		{ 90, 0,   0, -90, 0 },	// 4: like 1, base turned 90 deg anti-clockwise
	};

	public static void main(String[] args) {
		int step = args.length > 0 ? Integer.parseInt(args[0]) : 1;
		double[] p = POSES[step - 1];

		SerialConnection serial = new SerialConnection("/dev/cu.usbserial-FTF7AJ8S");
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		IRobotArmDirectControl robot = RobotArmApplication.createRobotArmPhysical(serial, true);
		System.out.println("Calibration pose " + step);
		double t = GeometryAL5D.ULNA_TUBE_ANGLE;
		robot.move(p[0], p[1], p[2] + t, p[3] - t, p[4], 2000);
		// close port only; the SSC32 keeps holding the pose
		serial.close();
	}
}
