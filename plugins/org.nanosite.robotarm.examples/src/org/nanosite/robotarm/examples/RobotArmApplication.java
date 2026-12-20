package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.common.DirectControlDispatcher;
import org.nanosite.robotarm.common.DirectMotion;
import org.nanosite.robotarm.common.IMotionStrategy;
import org.nanosite.robotarm.common.IRobotArmDirectControl;
import org.nanosite.robotarm.common.InverseKinematicsControl;
import org.nanosite.robotarm.common.SmoothArcMotion;
import org.nanosite.robotarm.controller.ISSC32;
import org.nanosite.robotarm.controller.ISerialConnection;
import org.nanosite.robotarm.controller.PhysicalMapper;
import org.nanosite.robotarm.controller.RobotArmPhysical;
import org.nanosite.robotarm.controller.SSC32Protocol;
import org.nanosite.robotarm.controller.SSC32;
import org.nanosite.robotarm.controller.SSC32Simu;
import org.nanosite.robotarm.controller.SerialConnection;
import org.nanosite.robotarm.simulator.RobotArmJ3D;
import org.nanosite.robotarm.simulator.RobotArmSimulator;
import org.nanosite.robotarm.simulator.SimCubes;


public class RobotArmApplication {
	private static RobotArmApplication self = null;

	public static void main(String[] args) {
		self = new RobotArmApplication();
		self.run(args);
	}

	private void run (String[] args) {
		System.out.println("RobotArmController.");

		boolean verbose = true;
		
		// arguments: "direct" or "smooth" (motion strategy, default smooth),
		//            "simu" (simulation only) or "both" (real arm and simulation)
		java.util.List<String> opts = java.util.Arrays.asList(args);
		boolean useSimu = opts.contains("simu") || opts.contains("both");
		boolean useArm = ! opts.contains("simu");

		DirectControlDispatcher dispatcher = new DirectControlDispatcher();
		if (useSimu) {
			// with the real arm, the simulation must not block: the arm provides the timing
			RobotArmJ3D simArm = new RobotArmSimulator().init(! useArm);
			// the real arm parks with fixed channel values: convert them into joint angles
			PhysicalMapper mapper = new PhysicalMapper(new Calibration());
			simArm.setParkingPoses(mapper.toAngles(SSC32Protocol.PRE_PARKING), mapper.toAngles(SSC32Protocol.PARKING),
					PhysicalMapper.toGripOpenMM(SSC32Protocol.PRE_PARKING[4]));
			// initial tower of the CubeTower demo: three cubes at the left position
			for (int h = 0; h < 3; h++)
				simArm.addCube(CubeTower.LEFT[0], CubeTower.LEFT[1], SimCubes.SIZE / 2 + h * SimCubes.SIZE);
			dispatcher.addClient(simArm);
		}
		if (useArm) {
			ISerialConnection serial = new SerialConnection("/dev/cu.usbserial-FTF7AJ8S");
			if (! serial.open()) {
				System.err.println("ERROR: serial connection could not be opened, aborting!");
				return;
			}
			dispatcher.addClient(createRobotArmPhysical(serial, verbose));
		}

		// create inverse-kinematics controller
		InverseKinematicsControl robot = new InverseKinematicsControl(dispatcher, verbose);

		IMotionStrategy strategy = opts.contains("direct") ? new DirectMotion() : new SmoothArcMotion(20, 0.3);
		System.out.println("Motion strategy: " + strategy.getClass().getSimpleName()
				+ ", target: " + (useArm ? "arm" : "") + (useArm && useSimu ? " + " : "") + (useSimu ? "simulation" : ""));
		robot.setMotionStrategy(strategy);
		
		// calibration procedure (set 0 for whole procedure or a number 1..6 for a single step)
//		calibrate(3, robotPhys);
//		test1(robotPhys);
		
//		Calibrator ctrl = new Calibrator(robot);
//		DominoTurm ctrl = new DominoTurm(robot);
//		SelfProgrammer ctrl = new SelfProgrammer(robot);
//		ShowcaseGENIVI ctrl = new ShowcaseGENIVI(robot);
		// smooth motion needs hardly any settle time after movements
		CubeTower ctrl = new CubeTower(robot, strategy instanceof DirectMotion ? 1.0 : 0.2);
//		PlaymobilStopMotion ctrl = new PlaymobilStopMotion(robot);
		ctrl.setTeachMode(opts.contains("teach"));
		if (opts.contains("first"))
			ctrl.runFirstStep();
		else
			ctrl.run();

		robot.shutdown();

		System.out.println("RobotArmController finished.");
		if (useSimu)
			System.out.println("Close the simulator window to exit.");
	}

	/**
	 * Create a new instance of the RobotArmPhysical controller.
	 * 
	 * @param port the serial port or null (for low-level simulation)
	 * @return the actual instance, or null on error
	 */
	public static RobotArmPhysical createRobotArmPhysical(ISerialConnection connection, boolean verbose) {
		ISSC32 ssc32 = null;
		if (connection==null) {
			ssc32 = new SSC32Simu();
		} else {
			ssc32 = new SSC32(connection);
		}
		return new RobotArmPhysical(ssc32, new Calibration(), verbose);
	}


	private void calibrate(int step, IRobotArmDirectControl robotDirect) {
		final int dt = 8000;
		
		if (step==0 || step==1) {
			System.out.println("Calibration step 1: humerus straight up, ulna parallel to ground, hand straight down");
			robotDirect.move(0, 0, 0, -90, 0, 2000);
			robotDirect.delay(dt);
		}
		
		if (step==0 || step==2) {
			System.out.println("Calibration step 2: humerus 45\" backwards, ulna parallel to ground, hand straight down");
			robotDirect.move(0, 45, -45, -90, 0, 2000);
			robotDirect.delay(dt);
		}

		if (step==0 || step==3) {
			System.out.println("Calibration step 3: humerus 30\" backwards, ulna parallel to ground, hand straight down");
			robotDirect.move(0, 30, -30, -90, 0, 2000);
			robotDirect.delay(dt);
		}

		if (step==0 || step==4) {
			System.out.println("Calibration step 4: humerus straight up, ulna straight up, hand straight up");
			robotDirect.move(0, 0, 90, 0, 0, 2000);
			robotDirect.delay(dt);
		}
		if (step==0 || step==5) {
			System.out.println("Calibration step 5: repeat 1");
			robotDirect.move(0, 0, 0, 0, 0, 2000);
			robotDirect.delay(dt);
		}
		if (step==0 || step==6) {
			System.out.println("Calibration step 6: humerus straight up, ulna parallel to ground, hand straight up");
			robotDirect.move(0, 0, 0, 90, 0, 2000);
			robotDirect.delay(dt);
		}
		if (step==0 || step==6) {
			System.out.println("Calibration step 6: base turn 90 DEG anti-clockwise, " +
					"humerus straight up, ulna parallel to ground, hand straight down");
			robotDirect.move(90, 0, 0, -90, 0, 2000);
			robotDirect.delay(dt);
		}	
	}

	private void test1(IRobotArmDirectControl robotDirect) {
		robotDirect.move(0, 0, 0, -90, 0, 2000);

		final int dt = 5000;
		for(int i=-45; i<=30; i+=15) {
			robotDirect.move(0, i, -i, -90, 0, 500);
			robotDirect.delay(dt);
		}
		for(int i=45; i>=-45; i-=15) {
			robotDirect.move(0, i, -i, -90, 0, 500);
			robotDirect.delay(dt);
		}
	}
	
	private void test2(IRobotArmDirectControl robotDirect) {
		final int dt = 5000;

		robotDirect.move(0, 20, 70, -90, 0, 2000);
		robotDirect.delay(dt);

		for(int i=45; i>=-30; i-=15) {
			robotDirect.move(0, 0, i, -i, 0, 500);
			robotDirect.delay(dt);
		}
		for(int i=-45; i<=30; i+=15) {
			robotDirect.move(0, 0, i, -i, 0, 500);
			robotDirect.delay(dt);
		}
	}

	// use this to calibrate the wrist rotate
	private void test3(IRobotArmDirectControl robotDirect) {
		final int dt = 5000;

		robotDirect.move(0, 20, 70, -90, 0, 2000);
		robotDirect.delay(dt);

		for(int i=45; i>=-90; i-=45) {
			robotDirect.move(0, 45, 0, i, 0, 500);
			robotDirect.delay(dt);
		}
		for(int i=-45; i<=45; i+=45) {
			robotDirect.move(0, 45, 0, i, 0, 500);
			robotDirect.delay(dt);
		}
	}

}

