package org.nanosite.robotarm.controller;

/**
 * This class builds SSC32 protocol messages from raw input data. 
 */
public class SSC32Protocol {

	/** Channel values 0..5 of the pre-parking position. */
	public static final int[] PRE_PARKING = { 1500, 2000, 2000, 700, 1000, 1475 };

	/** Channel values 0..5 of the parking position (channels 4 and 5 unchanged from pre-parking). */
	public static final int[] PARKING = { 1500, 2020, 2020, 750, 1000, 1475 };

	/**
	 * Build SSC32 command which moves the robot arm to a pre-parking position.
	 * 
	 * @param t the time interval for moving to the pre-parking position
	 * @return the SSC32 command
	 */
	public static String buildPreParkingCommand(int t) {
		int[] p = PRE_PARKING;
		return "#0P" + p[0] + "#1P" + p[1] + "#2P" + p[2] + "#3P" + p[3] + "#4P" + p[4] + "#5P" + p[5] + "T" + t;
	}

	/**
	 * Build SSC32 command which moves the robot arm to a parking position.
	 * 
	 * @param t the time interval for moving to the parking position
	 * @return the SSC32 command
	 */
	public static String buildParkingCommand(int t) {
		int[] p = PARKING;
		return "#0P" + p[0] + "#1P" + p[1] + "#2P" + p[2] + "#3P" + p[3] + "T" + t;
	}

	/**
	 * Build SSC32 command which controls the joints of the robot arm.
	 * 
	 * @param ch0 value for the base joint
	 * @param ch1 value for the humerus joint
	 * @param ch2 value for the ulna joint
	 * @param ch3 value for the hand joint
	 * @param ch5 value for the wrist rotation
	 * @param t the time interval for moving to the new position
	 * @return the SSC32 command
	 */
	public static String buildMoveCommand(int ch0, int ch1, int ch2, int ch3, int ch5, int t) {
		return "#0P" + ch0 + "#1P" + ch1 + "#2P" + ch2 + "#3P" + ch3 + "#5P" + ch5 + "T" + t;
	}

	/**
	 * Build SSC32 command which controls the gripper of the robot arm.
	 * 
	 * @param ch value for the gripper motor
	 * @param t the time interval for moving to the new position
	 * @return the SSC32 command
	 */
	public static String buildGrabCommand(int ch, int t) {
		return "#4P" + ch + "T" + t;
	}

}
