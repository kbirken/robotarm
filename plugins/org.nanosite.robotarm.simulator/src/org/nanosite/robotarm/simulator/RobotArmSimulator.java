package org.nanosite.robotarm.simulator;
import java.awt.BorderLayout;
import java.awt.GraphicsConfiguration;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;
import org.jogamp.java3d.ImageComponent;
import org.jogamp.java3d.ImageComponent2D;
import java.util.Timer;
import java.util.TimerTask;

import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.Canvas3D;
import org.jogamp.java3d.Transform3D;
import org.jogamp.java3d.TransformGroup;
import javax.swing.JFrame;
import org.jogamp.vecmath.Point3d;
import org.jogamp.vecmath.Vector3d;

import org.jogamp.java3d.utils.universe.SimpleUniverse;
import org.jogamp.java3d.utils.universe.Viewer;
import org.jogamp.java3d.utils.universe.ViewingPlatform;


public class RobotArmSimulator extends JFrame {

	private static final long serialVersionUID = 123456L;

	private SimpleUniverse universe = null;


	public RobotArmSimulator() {
		super("RobotArmSimulator");
	}
	
	public RobotArmJ3D init() {
		return init(true);
	}

	/**
	 * @param blocking false if the simulation runs in parallel to the real arm (which provides the timing)
	 */
	public RobotArmJ3D init(boolean blocking) {
		setDefaultCloseOperation(EXIT_ON_CLOSE);
//		setFocusableWindowState(true);
//		setFocusable(true);
        
		GraphicsConfiguration config = SimpleUniverse.getPreferredConfiguration();
		Canvas3D canvas = new Canvas3D(config);
		canvas.setSize(1200, 900);
//		universe = new SimpleUniverse(canvas);
		
		// manually create the viewing platform so that we can customize it
	    ViewingPlatform viewingPlatform = new ViewingPlatform();
	    viewingPlatform.getViewPlatform().setActivationRadius(300f);
	    final TransformGroup viewTransform = viewingPlatform.getViewPlatformTransform();
	    Transform3D t3d = new Transform3D();
	    // camera closer to the arm, looking at the working area in front of the base
	    t3d.lookAt(new Point3d(-0.75,0.15,0.55), new Point3d(-0.12,-0.1,0), new Vector3d(0,1,0));
	    t3d.invert();
	    viewTransform.setTransform(t3d);

	    // Set back clip distance so things don't disappear 
	    Viewer viewer = new Viewer(canvas);
	    viewer.getView().setBackClipDistance(300);
	    universe = new SimpleUniverse(viewingPlatform, viewer);

	    // optional: periodic snapshots rendered off-screen, e.g. -Dsim.snapshots=/tmp/snapshots
	    String snapshotDir = System.getProperty("sim.snapshots");
	    if (snapshotDir != null)
	    	startSnapshots(config, canvas, viewer, new File(snapshotDir),
	    			Integer.getInteger("sim.snapshotInterval", 1000));

//		universe.getViewingPlatform().setNominalViewingTransform();

	    final RobotArmJ3D robotarm = new RobotArmJ3D(blocking);
	    BranchGroup scene = robotarm.createSceneGraph();
		universe.addBranchGraph(scene);

		setLayout(new BorderLayout());
		add("Center", canvas);

		add(canvas);
		pack();
		setAlwaysOnTop(true);
		
		setVisible(true);
		try {
			Thread.sleep(1000);
		} catch (InterruptedException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		toFront();
		repaint();

		return robotarm;
	}

	private static final int SNAP_W = 1200, SNAP_H = 900;

	/**
	 * Render the scene off-screen into PNG files (snap_000.png, ...) in regular intervals.
	 */
	private Canvas3D offScreen = null;

	/**
	 * Render the current scene off-screen into a PNG file (same view as the window).
	 * Snapshots must have been enabled by -Dsim.snapshots.
	 */
	public synchronized void snapshot(File f) {
		if (offScreen == null)
			throw new IllegalStateException("snapshots not enabled (-Dsim.snapshots)");
		BufferedImage img = new BufferedImage(SNAP_W, SNAP_H, BufferedImage.TYPE_INT_RGB);
		offScreen.setOffScreenBuffer(new ImageComponent2D(ImageComponent.FORMAT_RGB, img));
		offScreen.renderOffScreenBuffer();
		offScreen.waitForOffScreenRendering();
		try {
			ImageIO.write(offScreen.getOffScreenBuffer().getImage(), "png", f);
		} catch (IOException e) {
			System.err.println("ERROR: cannot write snapshot " + f + ": " + e.getMessage());
		}
	}

	private void startSnapshots(GraphicsConfiguration config, Canvas3D onScreen, Viewer viewer, final File dir, int intervalMS) {
		dir.mkdirs();
		final Canvas3D off = new Canvas3D(config, true);
		offScreen = off;
		// same size and scale as the window's canvas, so that the snapshots show the same view
		double meterPerPixel = onScreen.getScreen3D().getPhysicalScreenWidth() / onScreen.getScreen3D().getSize().width;
		off.getScreen3D().setSize(SNAP_W, SNAP_H);
		off.getScreen3D().setPhysicalScreenWidth(meterPerPixel * SNAP_W);
		off.getScreen3D().setPhysicalScreenHeight(meterPerPixel * SNAP_H);
		viewer.getView().addCanvas3D(off);

		if (intervalMS <= 0)
			return;
		new Timer(true).schedule(new TimerTask() {
			private int count = 0;

			@Override
			public void run() {
				snapshot(new File(dir, String.format("snap_%03d.png", count++)));
			}
		}, intervalMS, intervalMS);
	}

}
