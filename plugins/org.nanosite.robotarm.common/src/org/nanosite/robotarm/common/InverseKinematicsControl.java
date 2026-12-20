package org.nanosite.robotarm.common;

import java.util.ArrayList;
import java.util.List;

public class InverseKinematicsControl implements IRobotArmPosControl {

	private final boolean verbose;
	
	private final IRobotArmDirectControl base;

	private IMotionStrategy motion = new DirectMotion();

	/** Last commanded pose, null if unknown (e.g., after reset). */
	private Pose current = null;

	/** Joint angles (b, c, d) of the last commanded pose, null if unknown. */
	private double[] currentJoints = null;

	/** Number of checked intermediate configurations between two waypoints. */
	private static final int CHECK_SAMPLES = 10;
	
	public InverseKinematicsControl(IRobotArmDirectControl base, boolean verbose) {
		this.verbose = verbose;
		this.base = base;
	}

	/**
	 * Select the strategy for subsequent movements (default: {@link DirectMotion}).
	 */
	public void setMotionStrategy(IMotionStrategy motion) {
		this.motion = motion;
	}

	@Override
	public boolean grab(int openMM) {
		return base.grab(openMM);
	}

	@Override
	public void delay(int millisec) {
		base.delay(millisec);
	}

	@Override
	public boolean reset() {
		current = null;
		currentJoints = null;
		return base.reset();
	}

	@Override
	public boolean shutdown() {
		current = null;
		currentJoints = null;
		return base.shutdown();
	}

	@Override
	public boolean move(double x, double y, double z, double aa, double rot, int t) {
		Pose target = new Pose(x, y, z, aa, rot);
		if (Double.isNaN(rot)) {
			System.err.println("ERROR: invalid wrist rotation!");
			return false;
		}

		// start pose unknown (first move after reset): no path can be planned
		IMotionStrategy strategy = current==null ? new DirectMotion() : motion;
		List<IMotionStrategy.Waypoint> path = strategy.plan(current, target, t);

		// compute and check all joint angles first, do not start a movement which cannot be completed
		List<InverseKinematics> joints = new ArrayList<InverseKinematics>(path.size());
		double[] prev = currentJoints;
		for (int i = 0; i < path.size(); i++) {
			Pose p = path.get(i).pose;
			InverseKinematics ik = new InverseKinematics(p.x, p.y, p.z, p.aa, verbose && i==path.size()-1);
			if (! ik.isValid()) {
				System.err.println("ERROR: invalid movement at waypoint " + p + "!");
				return false;
			}
			if (! base.isReachable(ik.getA(), ik.getB(), ik.getC(), ik.getD(), p.rot)) {
				System.err.println("ERROR: motor limits exceeded at waypoint " + p + "!");
				return false;
			}
			double[] next = { ik.getB(), ik.getC(), ik.getD() };
			String collision = checkTransition(prev, next);
			if (collision != null) {
				System.err.println("ERROR: collision on the way to " + p + ": " + collision + "!");
				return false;
			}
			prev = next;
			joints.add(ik);
		}

		for (int i = 0; i < path.size(); i++) {
			InverseKinematics ik = joints.get(i);
			IMotionStrategy.Waypoint wp = path.get(i);
			if (! base.move(ik.getA(), ik.getB(), ik.getC(), ik.getD(), wp.pose.rot, wp.t)) {
				current = null;
				return false;
			}
		}
		current = target;
		currentJoints = prev;
		return true;
	}

	/**
	 * Check the transition between two joint configurations. The servo controller
	 * interpolates the joint angles linearly, therefore intermediate configurations
	 * are sampled the same way. If the start configuration is unknown, only the target is checked.
	 */
	private static String checkTransition(double[] from, double[] to) {
		if (from == null)
			return CollisionCheck.check(to[0], to[1], to[2]);
		for (int k = 1; k <= CHECK_SAMPLES; k++) {
			double s = k / (double)CHECK_SAMPLES;
			String err = CollisionCheck.check(
					from[0] + (to[0] - from[0]) * s,
					from[1] + (to[1] - from[1]) * s,
					from[2] + (to[2] - from[2]) * s);
			if (err != null)
				return err;
		}
		return null;
	}


				
}
