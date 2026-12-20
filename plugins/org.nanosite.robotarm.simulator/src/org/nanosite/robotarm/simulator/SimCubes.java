package org.nanosite.robotarm.simulator;

import java.util.ArrayList;
import java.util.List;

import org.jogamp.java3d.Appearance;
import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.Group;
import org.jogamp.java3d.Material;
import org.jogamp.java3d.Node;
import org.jogamp.java3d.Transform3D;
import org.jogamp.java3d.TransformGroup;
import org.jogamp.java3d.utils.geometry.Box;
import org.jogamp.vecmath.Color3f;
import org.jogamp.vecmath.Vector3d;

/**
 * Cubes which can be grabbed, carried and released by the simulated gripper.
 *
 * Poses are given in scene coordinates (mm, see {@link SimBoard}). A grabbed cube follows
 * the gripper; a released cube drops vertically onto the board or onto the cube below.
 */
public class SimCubes {

	/** Edge length of a cube (mm). */
	public static final double SIZE = 23.0;

	/** Maximum distance between gripper center and cube center for grabbing a cube (mm). */
	private static final double GRAB_TOLERANCE = 10.0;

	private static final Color3f IVORY = new Color3f(0.95f, 0.9f, 0.78f);
	private static final Color3f BLACK = new Color3f(0.0f, 0.0f, 0.0f);

	private static class Cube {
		final TransformGroup tg;
		final Transform3D pose = new Transform3D();

		Cube(TransformGroup tg) {
			this.tg = tg;
		}

		Vector3d position() {
			Vector3d v = new Vector3d();
			pose.get(v);
			return v;
		}
	}

	private final BranchGroup root = new BranchGroup();
	private final List<Cube> cubes = new ArrayList<Cube>();

	private Cube held = null;
	private final Transform3D heldRelative = new Transform3D();

	public SimCubes() {
		root.setCapability(Group.ALLOW_CHILDREN_EXTEND);
		root.setCapability(Group.ALLOW_CHILDREN_WRITE);
	}

	/** The scene graph node containing all cubes, to be added to the scene before it gets live. */
	public Node getNode() {
		return root;
	}

	/**
	 * Add a cube (axis-aligned) with its center at the given robot coordinates (mm).
	 */
	public synchronized void add(double x, double y, double z) {
		Appearance ap = new Appearance();
		ap.setMaterial(new Material(IVORY, BLACK, IVORY, BLACK, 1.0f));
		TransformGroup tg = new TransformGroup();
		tg.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		float h = (float)(SIZE / 2);
		tg.addChild(new Box(h, h, h, ap));

		Cube c = new Cube(tg);
		c.pose.setTranslation(new Vector3d(-x, z, y));
		tg.setTransform(c.pose);
		cubes.add(c);

		BranchGroup bg = new BranchGroup();
		bg.addChild(tg);
		root.addChild(bg);
	}

	public synchronized boolean isHolding() {
		return held != null;
	}

	/**
	 * Grab the cube nearest to the gripper center, if close enough.
	 *
	 * @param gripper the gripper's pose (origin = gripper center)
	 * @return true if a cube has been grabbed
	 */
	public synchronized boolean grab(Transform3D gripper) {
		Vector3d g = new Vector3d();
		gripper.get(g);
		Cube best = null;
		double bestDist = GRAB_TOLERANCE;
		for (Cube c : cubes) {
			Vector3d d = c.position();
			d.sub(g);
			if (d.length() < bestDist) {
				best = c;
				bestDist = d.length();
			}
		}
		if (best == null)
			return false;

		held = best;
		Transform3D inv = new Transform3D(gripper);
		inv.invert();
		heldRelative.mul(inv, held.pose);
		return true;
	}

	/** Move a grabbed cube along with the gripper. */
	public synchronized void update(Transform3D gripper) {
		if (held == null)
			return;
		held.pose.mul(gripper, heldRelative);
		held.tg.setTransform(held.pose);
	}

	/**
	 * Release the grabbed cube: it drops vertically, keeping its rotation around the
	 * vertical axis, onto the board or the highest cube below.
	 */
	public synchronized void release() {
		if (held == null)
			return;
		Cube c = held;
		held = null;

		Vector3d p = c.position();

		// rotation around the vertical axis: direction of the cube's x axis in the horizontal plane
		Vector3d ax = new Vector3d(1, 0, 0);
		c.pose.transform(ax);
		double yaw = Math.atan2(-ax.z, ax.x);

		// support: board surface or top of the highest overlapping cube
		double support = 0.0;
		for (Cube o : cubes) {
			if (o == c)
				continue;
			Vector3d q = o.position();
			if (q.y < p.y && Math.hypot(q.x - p.x, q.z - p.z) < SIZE * 0.9)
				support = Math.max(support, q.y + SIZE / 2);
		}

		c.pose.rotY(yaw);
		c.pose.setTranslation(new Vector3d(p.x, support + SIZE / 2, p.z));
		c.tg.setTransform(c.pose);
	}
}
