package org.nanosite.robotarm.common;

import java.util.Collections;
import java.util.List;

/**
 * The original strategy: one single command to the target, the servo controller
 * interpolates all joints linearly. The path of the gripper is a curve determined by
 * the joint angles, speed is constant.
 */
public class DirectMotion implements IMotionStrategy {

	@Override
	public List<Waypoint> plan(Pose from, Pose to, int t) {
		return Collections.singletonList(new Waypoint(to, t));
	}
}
