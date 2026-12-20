package org.nanosite.robotarm.common;

import java.util.List;

/**
 * Strategy for moving the gripper from one pose to another.
 *
 * A strategy splits a movement into waypoints. Each waypoint is approached by the
 * servo controller with a linear interpolation of all joints within the given time.
 */
public interface IMotionStrategy {

	public class Waypoint {
		public final Pose pose;
		public final int t;

		public Waypoint(Pose pose, int t) {
			this.pose = pose;
			this.t = t;
		}
	}

	/**
	 * Plan a movement.
	 *
	 * @param from the current pose
	 * @param to the target pose
	 * @param t the total time for the movement (ms)
	 * @return the waypoints, the last one is the target pose
	 */
	List<Waypoint> plan(Pose from, Pose to, int t);
}
