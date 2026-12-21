package org.nanosite.robotarm.examples;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.nanosite.robotarm.common.GeometryAL5D;
import org.nanosite.robotarm.controller.PhysicalMapper;
import org.nanosite.robotarm.controller.SSC32Protocol;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Manual control of the real arm, e.g. for calibration: choose a start pose, then move
 * each servo in small steps with arrow buttons. Every change is printed with all channel values.
 */
public class JogUI {

	private static final String[] NAMES = { "Basis", "Oberarm", "Unterarm", "Hand", "Greifer", "Handdrehung" };

	private final SerialConnection serial;
	private final PhysicalMapper mapper = new PhysicalMapper(new Calibration());

	private final int[] pulse = new int[6];
	private final JLabel[] labels = new JLabel[6];
	private final JPanel channelPanel = new JPanel(new GridLayout(6, 6, 4, 4));
	private boolean poseKnown = false;

	public static void main(String[] args) {
		String port = args.length > 0 ? args[0] : "/dev/cu.usbserial-FTF7AJ8S";
		SerialConnection serial = new SerialConnection(port);
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		SwingUtilities.invokeLater(() -> new JogUI(serial).show());
	}

	private JogUI(SerialConnection serial) {
		this.serial = serial;
	}

	private void show() {
		Font font = new Font("SansSerif", Font.PLAIN, 20);

		JPanel poses = new JPanel(new GridLayout(1, 4, 4, 4));
		poses.add(poseButton("Park", SSC32Protocol.PARKING, font));
		poses.add(poseButton("Pose 1", pulses(0, 0, 0, -90, 0), font));
		poses.add(poseButton("Pose 2", pulses(0, 45, -45, -90, 0), font));
		poses.add(poseButton("Pose 2, Hand waagerecht", pulses(0, 45, -45, 0, 0), font));

		for (int ch = 0; ch < 6; ch++) {
			JLabel name = new JLabel(ch + " " + NAMES[ch]);
			name.setFont(font);
			labels[ch] = new JLabel("-", SwingConstants.CENTER);
			labels[ch].setFont(font);
			channelPanel.add(name);
			channelPanel.add(stepButton("◀◀", ch, -10, font));
			channelPanel.add(stepButton("◀", ch, -1, font));
			channelPanel.add(labels[ch]);
			channelPanel.add(stepButton("▶", ch, 1, font));
			channelPanel.add(stepButton("▶▶", ch, 10, font));
		}
		setChannelsEnabled(false);

		JFrame f = new JFrame("Robotarm manuell verfahren");
		f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		f.add(poses, BorderLayout.NORTH);
		f.add(channelPanel, BorderLayout.CENTER);
		f.setSize(900, 420);
		f.setAlwaysOnTop(true);
		f.setLocationRelativeTo(null);
		f.setVisible(true);
	}

	/**
	 * Channel values 0..5 for a calibration pose; the gripper keeps the parking value.
	 * Ulna and hand angles are given relative to the forearm tube, which is what can be checked by eye.
	 */
	private int[] pulses(double base, double humerus, double ulna, double hand, double rot) {
		double t = GeometryAL5D.ULNA_TUBE_ANGLE;
		List<Integer> m = mapper.move(base, humerus, ulna + t, hand - t, rot);
		return new int[] { m.get(0), m.get(1), m.get(2), m.get(3), SSC32Protocol.PARKING[4], m.get(4) };
	}

	private JButton poseButton(String text, int[] values, Font font) {
		JButton b = new JButton(text);
		b.setFont(font);
		b.addActionListener(e -> {
			System.arraycopy(values, 0, pulse, 0, 6);
			send(1500);
			poseKnown = true;
			setChannelsEnabled(true);
			System.out.println("pose " + text);
		});
		return b;
	}

	private JButton stepButton(String text, int ch, int step, Font font) {
		JButton b = new JButton(text);
		b.setFont(font);
		b.addActionListener(e -> {
			if (!poseKnown)
				return;
			pulse[ch] += step;
			send(100);
		});
		return b;
	}

	private void setChannelsEnabled(boolean enabled) {
		for (java.awt.Component c : channelPanel.getComponents())
			if (c instanceof JButton)
				c.setEnabled(enabled);
	}

	private void send(int t) {
		StringBuilder cmd = new StringBuilder();
		for (int ch = 0; ch < 6; ch++)
			cmd.append("#").append(ch).append("P").append(pulse[ch]);
		serial.send(cmd.append("T").append(t).toString());

		double[] a = mapper.toAngles(pulse);
		int[] joint = { 0, 1, 2, 3, -1, 4 };
		for (int ch = 0; ch < 6; ch++) {
			String deg = joint[ch] < 0
					? PhysicalMapper.toGripOpenMM(pulse[ch]) + " mm"
					: String.format(java.util.Locale.ROOT, "%.1f°", a[joint[ch]]);
			labels[ch].setText(pulse[ch] + "  (" + deg + ")");
		}
		System.out.println(java.util.Arrays.toString(pulse) + "  angles=" + String.format(java.util.Locale.ROOT,
				"[%.1f, %.1f, %.1f, %.1f, %.1f]", a[0], a[1], a[2], a[3], a[4]));
	}
}
