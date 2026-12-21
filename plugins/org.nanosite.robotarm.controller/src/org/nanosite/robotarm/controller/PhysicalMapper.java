package org.nanosite.robotarm.controller;

import static java.lang.Math.round;

import java.util.ArrayList;
import java.util.List;

import org.nanosite.robotarm.common.GeometryAL5D;
import org.nanosite.robotarm.common.ICalibration;

public class PhysicalMapper {
	
	private final ICalibration cal;
	
	public PhysicalMapper(ICalibration calibration) {
		this.cal = calibration;
	}

	/**
	 * Compute channel values from joint angles. The angles of ulna and hand refer to the line
	 * between the joint axes; the servos are calibrated relative to the forearm tube,
	 * see {@link GeometryAL5D#ULNA_TUBE_ANGLE}.
	 */
	public List<Integer> move(double base, double humerus, double ulna, double hand, double rot) {
		double a = base;
		double b = humerus;
		double c = ulna - GeometryAL5D.ULNA_TUBE_ANGLE;
		double d = hand + GeometryAL5D.ULNA_TUBE_ANGLE;

		// some basic geometric checks
		if (humerus+ulna < -50) {
			System.err.println("WARNING: b/c overrun!");
			return null;
		}

		// positive b, c and d should move robot upwards
		b = -b;
		d = -d;
		
		// rot is moving anti-clockwise
		double r = -rot;

		List<Integer> result = new ArrayList<Integer>();
		result.add(map(a, cal.getCh0()));
		result.add(map(b, cal.getCh1()));
		result.add(map(c, cal.getCh2()));
		result.add(map(d, cal.getCh3()));
		result.add(map(r, cal.getCh5()));

		// reject movement if any channel is out of its range
		ICalibration.Channel[] chs = { cal.getCh0(), cal.getCh1(), cal.getCh2(), cal.getCh3(), cal.getCh5() };
		int[] ids = { 0, 1, 2, 3, 5 };
		for (int i = 0; i < chs.length; i++) {
			if (! checkRange(ids[i], chs[i].min, chs[i].max, result.get(i)))
				return null;
		}
		return result;
	}

	/**
	 * Inverse of {@link #move}: compute joint angles from channel values.
	 *
	 * @param ch channel values 0..5 (channel 4, the gripper, is ignored)
	 * @return angles base, humerus, ulna, hand, rot (degrees)
	 */
	public double[] toAngles(int[] ch) {
		return new double[] {
			unmap(ch[0], cal.getCh0()),
			-unmap(ch[1], cal.getCh1()),
			unmap(ch[2], cal.getCh2()) + GeometryAL5D.ULNA_TUBE_ANGLE,
			-unmap(ch[3], cal.getCh3()) - GeometryAL5D.ULNA_TUBE_ANGLE,
			-unmap(ch[5], cal.getCh5())
		};
	}

	/** Inverse of {@link #grab}: gripper opening (mm) for a channel value. */
	public static int toGripOpenMM(int ch) {
		double fClosed = (ch - GeometryAL5D.gripOpen) / (double)(GeometryAL5D.gripClosed - GeometryAL5D.gripOpen);
		return (int)round((1.0 - fClosed) * GeometryAL5D.gripOpenMM);
	}

	private static double unmap(int value, ICalibration.Channel ch) {
		return (ch.offset - value) / ch.factor;
	}

	private int map(double value, ICalibration.Channel ch) {
		return (int)round(ch.offset - value * ch.factor);
	}

	public Integer grab(int openMM) {
		// TODO: physical grip width is non linear with motor position!
		double fClosed = 1.0 - (openMM/(double)GeometryAL5D.gripOpenMM);
		int ch = GeometryAL5D.gripOpen +
				(int)round(fClosed * (GeometryAL5D.gripClosed-GeometryAL5D.gripOpen));

		// gripper: clamp to valid range
		if (! checkRange(4, GeometryAL5D.gripOpen, GeometryAL5D.gripClosed, ch))
			ch = Math.max(GeometryAL5D.gripOpen, Math.min(GeometryAL5D.gripClosed, ch));

		return ch;
	}

	
	private static boolean checkRange(int id, int min, int max, int val) {
		if (val < min) {
			System.err.println("WARNING: channel " + id + " underrun (is " + val + ", min " + min + ").");
			return false;
		}
		if (val > max) {
			System.err.println("WARNING: channel " + id + " overrun (is " + val + ", max " + max + ").");
			return false;
		}
		return true;
	}

}
