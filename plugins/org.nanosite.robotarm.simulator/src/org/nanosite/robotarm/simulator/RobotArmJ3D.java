package org.nanosite.robotarm.simulator;

import java.util.Timer;
import java.util.TimerTask;

import org.jogamp.java3d.AmbientLight;
import org.jogamp.java3d.Appearance;
import org.jogamp.java3d.BoundingSphere;
import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.DirectionalLight;
import org.jogamp.java3d.Material;
import org.jogamp.java3d.Node;
import org.jogamp.java3d.Transform3D;
import org.jogamp.java3d.TransformGroup;
import org.jogamp.vecmath.Color3f;
import org.jogamp.vecmath.Point3d;
import org.jogamp.vecmath.Vector3f;

import org.nanosite.robotarm.common.GeometryAL5D;
import org.nanosite.robotarm.common.IRobotArmDirectControl;

import org.jogamp.java3d.utils.geometry.Cylinder;
import org.jogamp.java3d.utils.geometry.Box;


public class RobotArmJ3D implements IRobotArmDirectControl {

	// some colors
	private static Color3f black = new Color3f(0.0f, 0.0f, 0.0f);
	private static Color3f white = new Color3f(1.0f, 1.0f, 1.0f);
	private static Color3f red = new Color3f(0.7f, .15f, .15f);
	private static Color3f blue = new Color3f(0.15f, .15f, .7f);
	private static Color3f green = new Color3f(0.15f, .7f, .15f);
	private static Color3f darkGray = new Color3f(0.18f, 0.18f, 0.2f);

	// the transform groups for doing the arm movements
	private TransformGroup rotateBase = null;
	private TransformGroup rotateHumerus = null;
	private TransformGroup rotateUlna = null;
	private TransformGroup rotateHand = null;
	private TransformGroup rotateWrist = null;
	
	// the current angles
	private double angleBase;
	private double angleHumerus;
	private double angleUlna;
	private double angleHand;
	private double angleWrist;
	
	// the simulation time step duration (in milliseconds)
	private static final int DT = 20;

	private Timer timer = new Timer();
	private TimerTask task;
	
	private enum STATE { IDLE, MOVING };

	private STATE state = STATE.IDLE; 
	
	public double startAngleBase;
	private double startAngleHumerus;
	private double startAngleUlna;
	private double startAngleHand;
	private double startAngleWrist;

	private double targetAngleBase;
	private double targetAngleHumerus;
	private double targetAngleUlna;
	private double targetAngleHand;
	private double targetAngleWrist;

	private int i;
	private int n;

	// gripper: finger transforms and opening (mm), animated by the simulation timer
	private static final int GRAB_TIME = 250;
	private static final float FINGER_HALF_WIDTH = 2.5f;
	private TransformGroup fingerLeft = null;
	private TransformGroup fingerRight = null;
	private double gripOpen = 20.0;
	private double gripStart, gripTarget;
	private int gi = 0, gn = 0;

	// parking poses of the real arm (angles base, humerus, ulna, hand, rot), null if unknown
	private double[] preParking = null, parking = null;
	private int parkingGripMM = 20;

	// cubes which can be grabbed by the gripper
	private final SimCubes cubes = new SimCubes();

	/** If false, move() and delay() return immediately (when running in parallel to the real arm). */
	private final boolean blocking;

	public RobotArmJ3D() {
		this(true);
	}

	public RobotArmJ3D(boolean blocking) {
		this.blocking = blocking;
		this.angleBase = 0.0f;
		this.angleHumerus = 0.0f;
		this.angleUlna = 90.0f;
		this.angleHand = 45.0f;
		this.angleWrist = 0.0f;

		// start simulation timer task
		task = new TimerTask() {

			@Override
			public void run() {
				switch (state) {
				case IDLE:
					break;
				case MOVING:
					i = i + DT;
					if (i>n) i = n;

					double d = i/(double)n;
//					System.out.println("  d=" + d);
					setAngleBase(startAngleBase + d*(targetAngleBase-startAngleBase));
					setAngleHumerus(startAngleHumerus+ d*(targetAngleHumerus-startAngleHumerus));
					setAngleUlna(startAngleUlna+ d*(targetAngleUlna-startAngleUlna));
					setAngleHand(startAngleHand+ d*(targetAngleHand-startAngleHand));
					setAngleWrist(startAngleWrist+ d*(targetAngleWrist-startAngleWrist));
					
					if (i>=n)
						state = STATE.IDLE;
					break;
				}
				if (gi < gn) {
					gi = Math.min(gi + DT, gn);
					setGripOpen(gripStart + (gripTarget - gripStart) * gi / (double)gn);
				}
				if (cubes.isHolding())
					cubes.update(gripperTransform());
			}
		};
		timer.schedule(task, DT, DT); 
	}

	@Override
	public boolean move(double base, double humerus, double ulna, double hand, double rot, int t) {
		startAngleBase = angleBase;
		startAngleHumerus= angleHumerus;
		startAngleUlna= angleUlna;
		startAngleHand = angleHand;
		startAngleWrist = angleWrist;

		// positive angles at humerus, ulna and gripper should move robot upwards
		targetAngleBase = base;
		targetAngleHumerus= -humerus;
		targetAngleUlna= 90.0 - ulna;
		targetAngleHand = -hand;// + 90.0;
		// same direction as the real wrist (see PhysicalMapper): rot is moving anti-clockwise
		targetAngleWrist = -rot;
		
		i = 0;
		n = t;
		state = STATE.MOVING;

		delay(t);
		return true;
	}

	@Override
	public boolean grab(int openMM) {
		double target = Math.max(0, Math.min(GeometryAL5D.gripOpenMM, openMM));
		if (target < SimCubes.SIZE && !cubes.isHolding())
			cubes.grab(gripperTransform());
		else if (target > SimCubes.SIZE && cubes.isHolding())
			cubes.release();
		// the jaws stop at the cube
		if (cubes.isHolding())
			target = Math.max(target, SimCubes.SIZE);

		gripStart = gripOpen;
		gripTarget = target;
		gi = 0;
		gn = GRAB_TIME;
		delay(GRAB_TIME);
		return true;
	}

	/**
	 * Add a cube (axis-aligned) with its center at the given robot coordinates (mm).
	 */
	public void addCube(double x, double y, double z) {
		cubes.add(x, y, z);
	}

	/**
	 * Add a cube standing on the board with the given faces on top, in front (robot x+) and on
	 * the right (robot y-), and a rotation about the vertical axis (degrees, counter-clockwise
	 * seen from above).
	 */
	public void addCube(double x, double y, int top, int front, int right, double yawDeg) {
		cubes.add(x, y, top, front, right, yawDeg);
	}

	/**
	 * Pose of the gripper center in scene coordinates, following the same chain of
	 * transforms as the scene graph (see createSceneGraph and attachSegment).
	 */
	private Transform3D gripperTransform() {
		Transform3D t = rotation(2, angleBase);
		t.mul(translationY(GeometryAL5D.BASE_HEIGHT));
		t.mul(rotation(3, angleHumerus));
		t.mul(translationY(GeometryAL5D.HUMERUS_LENGTH));
		t.mul(rotation(3, angleUlna));
		t.mul(translationY(GeometryAL5D.ULNA_LENGTH));
		t.mul(rotation(3, angleHand));
		t.mul(translationY(GeometryAL5D.HAND_LENGTH));
		t.mul(rotation(2, angleWrist));
		return t;
	}

	private static Transform3D rotation(int dim, double aDeg) {
		Transform3D t = new Transform3D();
		if (dim == 2)
			t.rotY(Math.toRadians(aDeg));
		else
			t.rotZ(Math.toRadians(aDeg));
		return t;
	}

	private static Transform3D translationY(float y) {
		Transform3D t = new Transform3D();
		t.setTranslation(new Vector3f(0.0f, y, 0.0f));
		return t;
	}

	private void setGripOpen(double openMM) {
		gripOpen = openMM;
		if (fingerLeft == null)
			return;
		float dz = (float)openMM / 2 + FINGER_HALF_WIDTH;
		setFingerPos(fingerLeft, -dz);
		setFingerPos(fingerRight, dz);
	}

	private static void setFingerPos(TransformGroup tg, float z) {
		Transform3D t = new Transform3D();
		// fingers reach from the palm to slightly beyond the gripper center (y=0);
		// the jaws open sideways, perpendicular to the plane of the arm (z axis)
		t.setTranslation(new Vector3f(0.0f, -10.0f, z));
		tg.setTransform(t);
	}

	@Override
	public void delay(int millisec) {
		if (!blocking)
			return;
		try {
			Thread.sleep(millisec);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

	/**
	 * Set the parking poses of the real arm (angles base, humerus, ulna, hand, rot) and
	 * put the simulated arm into the parking pose immediately.
	 */
	public void setParkingPoses(double[] preParking, double[] parking, int gripMM) {
		this.preParking = preParking;
		this.parking = parking;
		this.parkingGripMM = gripMM;
		// same conversion as in move()
		setAngleBase(parking[0]);
		setAngleHumerus(-parking[1]);
		setAngleUlna(90.0 - parking[2]);
		setAngleHand(-parking[3]);
		setAngleWrist(-parking[4]);
		setGripOpen(gripMM);
	}

	@Override
	public boolean reset() {
		if (parking == null) {
			delay(2000);
			return move(0.0, 0.0, 0.0, -45.0, 0.0, 500);
		}
		// same sequence and timing as SSC32.reset()
		delay(500);
		move(preParking[0], preParking[1], preParking[2], preParking[3], preParking[4], 500);
		grab(parkingGripMM);
		return move(parking[0], parking[1], parking[2], parking[3], parking[4], 1000);
	}

	@Override
	public boolean shutdown() {
		return reset();
	}


	public void setAngleBase(double aDeg) {
//		System.out.println("  base=" + aDeg);
		angleBase = aDeg;
		setRotateY(rotateBase, aDeg);
	}

	public void setAngleHumerus(double aDeg) {
//		System.out.println("  humerus=" + aDeg);
		angleHumerus = aDeg;
		setRotateZ(rotateHumerus, aDeg);
	}

	public void setAngleUlna(double aDeg) {
//		System.out.println("  ulna=" + aDeg);
		angleUlna = aDeg;
		setRotateZ(rotateUlna, aDeg);
	}

	public void setAngleHand(double aDeg) {
//		System.out.println("  hand=" + aDeg);
		angleHand = aDeg;
		setRotateZ(rotateHand, aDeg);
	}

	public void setAngleWrist(double aDeg) {
//		System.out.println("  gripper=" + aDeg);
		angleWrist= aDeg;
		setRotateY(rotateWrist, aDeg);
	}

	private static void setRotateY(TransformGroup tg, double aDeg) {
		Transform3D tRotate1 = new Transform3D();
		tRotate1.rotY(Math.toRadians(aDeg));
		tg.setTransform(tRotate1);
	}

	private static void setRotateZ(TransformGroup tg, double aDeg) {
		Transform3D tRotate1 = new Transform3D();
		tRotate1.rotZ(Math.toRadians(aDeg));
		tg.setTransform(tRotate1);
	}


	/**
	 * Initialize J3D scene graph.
	 * 
	 * It consists of the full 3D robot arm model.
	 * 
	 * @return the J3D TransformGroup representing the robot arm model.
	 */
	public BranchGroup createSceneGraph() {
		TransformGroup tgAll = new TransformGroup();
		
		TransformGroup tgGripper = new TransformGroup();
		tgGripper.addChild(createGripper(blue));

		TransformGroup tgHand = new TransformGroup();
		// the hand ends at the palm (HAND_LENGTH is measured to the gripper center)
		tgHand.addChild(createAxis(GeometryAL5D.HAND_LENGTH - 29.0f, red));

		rotateWrist = attachSegment(tgHand, GeometryAL5D.HAND_LENGTH, tgGripper, angleWrist, 2);

		TransformGroup tgUlna = new TransformGroup();
		tgUlna.addChild(createAxis(GeometryAL5D.ULNA_LENGTH, white));

		rotateHand = attachSegment(tgUlna, GeometryAL5D.ULNA_LENGTH, tgHand, angleHand, 3);

		TransformGroup tgHumerus = new TransformGroup();
		tgHumerus.addChild(createAxis(GeometryAL5D.HUMERUS_LENGTH, red));
//		Transform3D yAxis = new Transform3D();
//		Alpha rotationAlpha = new Alpha(-1, 4000);
//		RotationInterpolator rotator = new RotationInterpolator(rotationAlpha,
//				tgCube, yAxis, 0.0f, (float) Math.PI * 2.0f);
//		BoundingSphere bounds1 = new BoundingSphere(new Point3d(0.0, 0.0, 0.0), 100.0);
//		rotator.setSchedulingBounds(bounds1);
//		tgCube.addChild(rotator);

		rotateUlna = attachSegment(tgHumerus, GeometryAL5D.HUMERUS_LENGTH, tgUlna, angleUlna, 3);
		
//		tgAll.addChild(tgHumerus);

		TransformGroup tg2 = new TransformGroup();
		Transform3D tRotate1 = new Transform3D();
		tRotate1.rotX(Math.toRadians(90.0f));
		tg2.setTransform(tRotate1);
		Appearance ap2 = new Appearance();
		ap2.setMaterial(new Material(red, black, red, black, 1.0f));
		tg2.addChild(new Cylinder(1.0f, GeometryAL5D.BASE_WIDTH*1.1f, ap2));
		tgHumerus.addChild(tg2);
		

		TransformGroup tgBase = new TransformGroup();
		tgBase.addChild(createBase(GeometryAL5D.BASE_WIDTH, GeometryAL5D.BASE_HEIGHT));
//		Transform3D tBase = new Transform3D();
//		tBase.setTranslation(new Vector3f(0.0f, BASE_HEIGHT/2, 0.0f));
//		tgBase.setTransform(tBase);
		
		// pack arm above base into TransformGroup to allow rotating at the base
		rotateBase = new TransformGroup();
		rotateBase.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		Transform3D tRotate = new Transform3D();
		tRotate.rotY(Math.toRadians(angleBase));
		rotateBase.setTransform(tRotate);

		
		rotateHumerus = attachSegment(rotateBase, GeometryAL5D.BASE_HEIGHT, tgHumerus, angleHumerus, 3);
		
		tgBase.addChild(rotateBase);
		tgAll.addChild(tgBase);
		
		// add board with coordinate grid, and the cubes
		tgAll.addChild(SimBoard.create());
		tgAll.addChild(cubes.getNode());
		
		// scale and move whole scene
		Transform3D tScale = new Transform3D();
		tScale.setScale(0.001f);
		Transform3D tMove = new Transform3D();
		tMove.setTranslation(new Vector3f(0.0f, -0.2f, 0.0f));
		tMove.mul(tScale);
		tgAll.setTransform(tMove);
//		tgAll.setTransform(tScale);
		
		BranchGroup objRoot = new BranchGroup();
		objRoot.addChild(tgAll);

		// create lights
		Color3f light1Color = new Color3f(1f, 1f, 1f);
		BoundingSphere bounds = new BoundingSphere(new Point3d(0.0, 0.0, 0.0), 100.0);
		Vector3f light1Direction = new Vector3f(4.0f, -7.0f, -12.0f);
		DirectionalLight light1 = new DirectionalLight(light1Color, light1Direction);
		light1.setInfluencingBounds(bounds);
		objRoot.addChild(light1);
		AmbientLight ambientLight = new AmbientLight(new Color3f(.5f, .5f, .5f));
		ambientLight.setInfluencingBounds(bounds);
		objRoot.addChild(ambientLight);

		objRoot.compile();
		return objRoot;
	}
	

	private Node createAxis(float length, Color3f color) {
		TransformGroup tg = new TransformGroup();

		Appearance ap = new Appearance();
		ap.setMaterial(new Material(color, black, color, black, 1.0f));
		   
		tg.addChild(new Cylinder(GeometryAL5D.SEGMENT_WIDTH / 2, length, ap));

		Transform3D t = new Transform3D();
		t.setTranslation(new Vector3f(0.0f, length/2, 0.0f));
		tg.setTransform(t);

		return tg;
	}
	
	/**
	 * Gripper: a palm plate behind the gripper center and two parallel fingers.
	 * The local y axis points along the hand, y=0 is the gripper center.
	 */
	private Node createGripper(Color3f color) {
		TransformGroup tg = new TransformGroup();

		Appearance ap = new Appearance();
		ap.setMaterial(new Material(color, black, color, black, 1.0f));

		// palm
		TransformGroup palm = new TransformGroup();
		Transform3D t = new Transform3D();
		t.setTranslation(new Vector3f(0.0f, -27.0f, 0.0f));
		palm.setTransform(t);
		palm.addChild(new Box(8.0f, 2.0f, GeometryAL5D.gripOpenMM / 2 + 2 * FINGER_HALF_WIDTH, ap));
		tg.addChild(palm);

		// fingers (30 mm long, from y=-25 to y=+5)
		fingerLeft = createFinger(ap);
		fingerRight = createFinger(ap);
		tg.addChild(fingerLeft);
		tg.addChild(fingerRight);
		setGripOpen(gripOpen);

		return tg;
	}

	private static TransformGroup createFinger(Appearance ap) {
		TransformGroup tg = new TransformGroup();
		tg.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		tg.addChild(new Box(8.0f, 15.0f, FINGER_HALF_WIDTH, ap));
		return tg;
	}

	private Node createBase(float width, float height) {
		TransformGroup tg = new TransformGroup();

		Appearance ap1 = new Appearance();
		ap1.setMaterial(new Material(darkGray, black, darkGray, black, 1.0f));
		tg.addChild(new Cylinder(width/2, height, ap1));

		Transform3D t = new Transform3D();
		t.setTranslation(new Vector3f(0.0f, height/2, 0.0f));
		tg.setTransform(t);

		return tg;
	}
	
	private TransformGroup attachSegment(
			TransformGroup host, float hostLength,
			Node segment, double angleDeg,
			int dim
	) {
		// pack segment into TransformGroup for rotate
		TransformGroup tg = new TransformGroup();
		tg.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);

		Transform3D tRotate = new Transform3D();
		double angleRad = Math.toRadians(angleDeg);
		switch (dim) {
		case 1: tRotate.rotX(angleRad); break;
		case 2: tRotate.rotY(angleRad); break;
		case 3: tRotate.rotZ(angleRad); break;
		}
		
		tg.setTransform(tRotate);
		tg.addChild(segment);
		
		// put this transform group into another for translate
		TransformGroup tg2 = new TransformGroup();
		tg2.addChild(tg);

		Transform3D tTrans = new Transform3D();
		tTrans.setTranslation(new Vector3f(0.0f, hostLength, 0.0f));
		tg2.setTransform(tTrans);

		host.addChild(tg2);

		return tg;
	}


}
