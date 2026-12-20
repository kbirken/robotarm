package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.common.DirectMotion;
import org.nanosite.robotarm.common.InverseKinematicsControl;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Move the gripper to one position and leave the arm there (no parking), e.g. for camera-guided
 * positioning step by step.
 *
 * Usage: MoveTo <x> <y> <z> <aa> <rot> [gripMM] [t]
 */
public class MoveTo {

	public static void main(String[] args) {
		double[] p = new double[5];
		for (int i = 0; i < 5; i++)
			p[i] = Double.parseDouble(args[i]);
		int t = args.length > 6 ? Integer.parseInt(args[6]) : 1000;

		SerialConnection serial = new SerialConnection("/dev/cu.usbserial-FTF7AJ8S");
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		InverseKinematicsControl robot = new InverseKinematicsControl(
				RobotArmApplication.createRobotArmPhysical(serial, false), false);
		robot.setMotionStrategy(new DirectMotion());

		boolean ok = robot.move(p[0], p[1], p[2], p[3], p[4], t);
		if (ok && args.length > 5)
			robot.grab(Integer.parseInt(args[5]));
		System.out.println(ok ? "*** at " + String.join(" ", args) : "*** not reachable");
		// close the port only; the SSC32 keeps holding the position
		serial.close();
	}
}
