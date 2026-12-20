package org.nanosite.robotarm.common;

public interface IRobotArmDirectControl extends IRobotArmBaseControl {

	/**
	 * Move motors to given angles (in degrees)
	 * 
	 * @return true if successful, false on error
	 */
	public abstract boolean move(double base, double humerus, double ulna, double hand, double rot, int t);

	/**
	 * Check if the given angles (in degrees) are within the limits of the motors.
	 * 
	 * @return true if the angles can be reached
	 */
	public default boolean isReachable(double base, double humerus, double ulna, double hand, double rot) {
		return true;
	}
}
