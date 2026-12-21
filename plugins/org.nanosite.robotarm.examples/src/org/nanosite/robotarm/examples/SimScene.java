package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.controller.PhysicalMapper;
import org.nanosite.robotarm.controller.SSC32Protocol;
import org.nanosite.robotarm.simulator.RobotArmJ3D;
import org.nanosite.robotarm.simulator.RobotArmSimulator;

/**
 * Show the simulator with the parked arm and cubes lying on the board, e.g. to compare a real
 * scene with the model.
 *
 * Usage: SimScene <x>,<y>,<top>,<front>,<right>[,<yaw>] ...
 *   one argument per cube: center (mm), pips on top, on the face pointing forward (x+) and on
 *   the face pointing right (y-), rotation about the vertical axis in degrees (counter-clockwise
 *   seen from above)
 */
public class SimScene {

	public static void main(String[] args) {
		RobotArmJ3D arm = new RobotArmSimulator().init(true);
		PhysicalMapper mapper = new PhysicalMapper(new Calibration());
		arm.setParkingPoses(mapper.toAngles(SSC32Protocol.PRE_PARKING), mapper.toAngles(SSC32Protocol.PARKING),
				PhysicalMapper.toGripOpenMM(SSC32Protocol.PRE_PARKING[4]));
		for (String a : args) {
			String[] v = a.split(",");
			arm.addCube(Double.parseDouble(v[0]), Double.parseDouble(v[1]), Integer.parseInt(v[2]),
					Integer.parseInt(v[3]), Integer.parseInt(v[4]), v.length > 5 ? Double.parseDouble(v[5]) : 0);
		}
		arm.reset();
		System.out.println("Close the simulator window to exit.");
	}
}
