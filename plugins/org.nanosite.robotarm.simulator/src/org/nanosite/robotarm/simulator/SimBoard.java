package org.nanosite.robotarm.simulator;

import java.util.ArrayList;
import java.util.List;

import org.jogamp.java3d.Appearance;
import org.jogamp.java3d.GeometryArray;
import org.jogamp.java3d.LineArray;
import org.jogamp.java3d.LineAttributes;
import org.jogamp.java3d.Material;
import org.jogamp.java3d.Node;
import org.jogamp.java3d.Shape3D;
import org.jogamp.java3d.Transform3D;
import org.jogamp.java3d.TransformGroup;
import org.jogamp.java3d.utils.geometry.Box;
import org.jogamp.vecmath.Color3f;
import org.jogamp.vecmath.Point3f;
import org.jogamp.vecmath.Vector3f;

/**
 * The wooden board the robot arm is mounted on, with a coordinate grid on its surface.
 *
 * Coordinates of the simulation scene (mm): X = -x, Y = z, Z = y of the robot's
 * coordinate system (x forward, y left, z up, origin at the bottom center of the base).
 * The board's surface is at z = 0.
 */
public class SimBoard {

	// board extents in robot coordinates (mm); front, left and right edge measured 2026-12-20,
	// back edge estimated from photos
	public static final float X_MIN = -260.0f, X_MAX = 145.5f;
	public static final float Y_MIN = -100.5f, Y_MAX = 93.5f;

	/** Board thickness: one cube. */
	public static final float THICKNESS = (float)SimCubes.SIZE;

	private static final float GRID_FINE = 10.0f, GRID_COARSE = 50.0f;

	private static final Color3f WOOD = new Color3f(0.85f, 0.68f, 0.45f);
	private static final Color3f BLACK = new Color3f(0.0f, 0.0f, 0.0f);
	private static final Color3f LINE_FINE = new Color3f(0.62f, 0.47f, 0.30f);
	private static final Color3f LINE_COARSE = new Color3f(0.30f, 0.20f, 0.10f);
	private static final Color3f AXIS_X = new Color3f(0.85f, 0.1f, 0.1f);
	private static final Color3f AXIS_Y = new Color3f(0.1f, 0.6f, 0.1f);

	public static Node create() {
		TransformGroup tg = new TransformGroup();

		// board
		Appearance ap = new Appearance();
		ap.setMaterial(new Material(WOOD, BLACK, WOOD, BLACK, 1.0f));
		TransformGroup tgBoard = new TransformGroup();
		Transform3D t = new Transform3D();
		t.setTranslation(new Vector3f(-(X_MIN + X_MAX) / 2, -THICKNESS / 2, (Y_MIN + Y_MAX) / 2));
		tgBoard.setTransform(t);
		tgBoard.addChild(new Box((X_MAX - X_MIN) / 2, THICKNESS / 2, (Y_MAX - Y_MIN) / 2, ap));
		tg.addChild(tgBoard);

		// grid slightly above the surface to avoid z-fighting
		tg.addChild(createGrid(0.3f));
		return tg;
	}

	private static Node createGrid(float h) {
		List<Point3f> pts = new ArrayList<Point3f>();
		List<Color3f> cols = new ArrayList<Color3f>();

		// lines parallel to the x axis (constant y)
		for (float y = (float)Math.ceil(Y_MIN / GRID_FINE) * GRID_FINE; y <= Y_MAX; y += GRID_FINE)
			addLine(pts, cols, X_MIN, y, X_MAX, y, h, y == 0 ? AXIS_X : color(y));
		// lines parallel to the y axis (constant x)
		for (float x = (float)Math.ceil(X_MIN / GRID_FINE) * GRID_FINE; x <= X_MAX; x += GRID_FINE)
			addLine(pts, cols, x, Y_MIN, x, Y_MAX, h, x == 0 ? AXIS_Y : color(x));

		LineArray lines = new LineArray(pts.size(), GeometryArray.COORDINATES | GeometryArray.COLOR_3);
		lines.setCoordinates(0, pts.toArray(new Point3f[0]));
		lines.setColors(0, cols.toArray(new Color3f[0]));

		Appearance ap = new Appearance();
		ap.setLineAttributes(new LineAttributes(1.5f, LineAttributes.PATTERN_SOLID, true));
		return new Shape3D(lines, ap);
	}

	private static Color3f color(float v) {
		return Math.abs(v % GRID_COARSE) < 0.01f ? LINE_COARSE : LINE_FINE;
	}

	/** Add a line between two points given in robot coordinates (x, y) at height h. */
	private static void addLine(List<Point3f> pts, List<Color3f> cols,
			float x1, float y1, float x2, float y2, float h, Color3f c) {
		pts.add(new Point3f(-x1, h, y1));
		pts.add(new Point3f(-x2, h, y2));
		cols.add(c);
		cols.add(c);
	}
}
