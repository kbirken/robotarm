package org.nanosite.robotarm.simulator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.jogamp.java3d.Appearance;
import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.Group;
import org.jogamp.java3d.Material;
import org.jogamp.java3d.Node;
import org.jogamp.java3d.Transform3D;
import org.jogamp.java3d.TransformGroup;
import org.jogamp.java3d.utils.geometry.Box;
import org.jogamp.java3d.utils.geometry.Cylinder;
import org.jogamp.vecmath.AxisAngle4d;
import org.jogamp.vecmath.Color3f;
import org.jogamp.vecmath.Matrix3d;
import org.jogamp.vecmath.Vector3d;
import org.jogamp.vecmath.Vector3f;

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

	private static final Color3f WOOD = new Color3f(0.93f, 0.80f, 0.60f);
	private static final Color3f PIP = new Color3f(0.05f, 0.05f, 0.05f);
	private static final Color3f BLACK = new Color3f(0.0f, 0.0f, 0.0f);

	/** Pip radius and distance of the outer pips from the face center (mm). */
	private static final float PIP_RADIUS = 2.0f, PIP_OFFSET = 6.0f;

	/** Same random orientations of the dice on every run. */
	private final Random random = new Random(42);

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
		TransformGroup tg = new TransformGroup();
		tg.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		tg.addChild(createDie());

		// random face up and a slight twist, like real stacked dice
		Cube c = new Cube(tg);
		Transform3D flip = new Transform3D();
		flip.rotX(Math.PI / 2 * random.nextInt(4));
		Transform3D turn = new Transform3D();
		turn.rotZ(Math.PI / 2 * random.nextInt(4));
		c.pose.rotY(Math.toRadians(random.nextDouble() * 8 - 4));
		c.pose.mul(flip);
		c.pose.mul(turn);
		c.pose.setTranslation(new Vector3d(-x, z, y));
		tg.setTransform(c.pose);
		cubes.add(c);

		BranchGroup bg = new BranchGroup();
		bg.addChild(tg);
		root.addChild(bg);
	}

	/** A wooden die with black pips; opposite faces add up to seven. */
	private static Node createDie() {
		TransformGroup die = new TransformGroup();
		float h = (float)(SIZE / 2);

		Appearance wood = new Appearance();
		wood.setMaterial(new Material(WOOD, BLACK, WOOD, new Color3f(0.2f, 0.2f, 0.2f), 8.0f));
		die.addChild(new Box(h, h, h, wood));

		Appearance pip = new Appearance();
		pip.setMaterial(new Material(PIP, BLACK, PIP, BLACK, 1.0f));

		// faces: number of pips and rotation mapping the y axis onto the face normal
		addFace(die, pip, 1, 'y', 0);
		addFace(die, pip, 6, 'x', 180);
		addFace(die, pip, 2, 'z', -90);
		addFace(die, pip, 5, 'z', 90);
		addFace(die, pip, 3, 'x', 90);
		addFace(die, pip, 4, 'x', -90);
		return die;
	}

	private static void addFace(TransformGroup die, Appearance ap, int n, char axis, double deg) {
		float s = PIP_OFFSET;
		float[][] uv;
		switch (n) {
		case 1: uv = new float[][] { {0, 0} }; break;
		case 2: uv = new float[][] { {-s, -s}, {s, s} }; break;
		case 3: uv = new float[][] { {-s, -s}, {0, 0}, {s, s} }; break;
		case 4: uv = new float[][] { {-s, -s}, {-s, s}, {s, -s}, {s, s} }; break;
		case 5: uv = new float[][] { {-s, -s}, {-s, s}, {0, 0}, {s, -s}, {s, s} }; break;
		default: uv = new float[][] { {-s, -s}, {-s, 0}, {-s, s}, {s, -s}, {s, 0}, {s, s} }; break;
		}
		Transform3D face = new Transform3D();
		if (axis == 'x')
			face.rotX(Math.toRadians(deg));
		else if (axis == 'z')
			face.rotZ(Math.toRadians(deg));

		for (float[] p : uv) {
			// pip as flat disc on the face (local y = face normal), slightly raised
			Transform3D t = new Transform3D();
			t.setTranslation(new Vector3f(p[0], (float)(SIZE / 2) + 0.05f, p[1]));
			Transform3D m = new Transform3D(face);
			m.mul(t);
			TransformGroup tg = new TransformGroup(m);
			tg.addChild(new Cylinder(PIP_RADIUS, 0.3f, ap));
			die.addChild(tg);
		}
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
	 * Release the grabbed cube: it drops vertically onto the board or the highest cube below.
	 * Its small tilt from the gripper is removed, so that the face nearest to the top lies flat.
	 */
	public synchronized void release() {
		if (held == null)
			return;
		Cube c = held;
		held = null;

		Vector3d p = c.position();
		Matrix3d rot = new Matrix3d();
		c.pose.get(rot);

		// cube axis closest to vertical, rotated exactly onto the vertical
		Vector3d best = null;
		for (int k = 0; k < 3; k++) {
			Vector3d ax = new Vector3d();
			rot.getColumn(k, ax);
			if (best == null || Math.abs(ax.y) > Math.abs(best.y))
				best = ax;
		}
		Vector3d up = new Vector3d(0, Math.signum(best.y), 0);
		Vector3d axis = new Vector3d();
		axis.cross(best, up);
		if (axis.length() > 1e-9) {
			Matrix3d corr = new Matrix3d();
			corr.set(new AxisAngle4d(axis, best.angle(up)));
			corr.mul(rot);
			rot = corr;
		}

		// support: board surface or top of the highest overlapping cube
		double support = 0.0;
		for (Cube o : cubes) {
			if (o == c)
				continue;
			Vector3d q = o.position();
			if (q.y < p.y && Math.hypot(q.x - p.x, q.z - p.z) < SIZE * 0.9)
				support = Math.max(support, q.y + SIZE / 2);
		}

		c.pose.set(rot, new Vector3d(p.x, support + SIZE / 2, p.z), 1.0);
		c.tg.setTransform(c.pose);
	}
}
