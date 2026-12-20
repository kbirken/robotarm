package org.nanosite.robotarm.examples;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.nanosite.robotarm.common.DirectMotion;
import org.nanosite.robotarm.common.InverseKinematicsControl;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Manual control of the gripper position (x, y, z in mm, angle of attack and wrist rotation in degrees)
 * via inverse kinematics, e.g. for finding the cube positions of a demo. Choose a start position,
 * then move with the arrow buttons. Every position reached is printed.
 */
public class PositionUI {

	private static final String[] NAMES = { "x (vor)", "y (links)", "z (hoch)", "Anstellwinkel", "Handdrehung" };

	private final InverseKinematicsControl robot;

	// x, y, z, aa, rot
	private final double[] pos = new double[5];
	private final JLabel[] labels = new JLabel[5];
	private final JLabel status = new JLabel(" ", SwingConstants.CENTER);
	private final JPanel controls = new JPanel(new GridLayout(6, 6, 4, 4));

	public static void main(String[] args) {
		String port = args.length > 0 ? args[0] : "/dev/cu.usbserial-FTF7AJ8S";
		SerialConnection serial = new SerialConnection(port);
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		InverseKinematicsControl robot = new InverseKinematicsControl(
				RobotArmApplication.createRobotArmPhysical(serial, false), false);
		robot.setMotionStrategy(new DirectMotion());
		SwingUtilities.invokeLater(() -> new PositionUI(robot).show());
	}

	private PositionUI(InverseKinematicsControl robot) {
		this.robot = robot;
	}

	private void show() {
		Font font = new Font("SansSerif", Font.PLAIN, 20);

		// start positions: 50 mm above the grip position of each cube in the towers of the CubeTower demo
		JPanel presets = new JPanel(new GridLayout(2, 3, 4, 4));
		for (double[] t : new double[][] { CubeTower.LEFT, CubeTower.RIGHT })
			for (int h = 1; h <= 3; h++)
				presets.add(presetButton((t == CubeTower.LEFT ? "Links h" : "Rechts h") + h,
						new double[] { t[0], t[1], t[2] + (h - 1) * CubeTower.CUBE_SIZE + 50, t[4], t[3] }, font));

		for (int i = 0; i < 5; i++) {
			JLabel name = new JLabel(NAMES[i]);
			name.setFont(font);
			labels[i] = new JLabel("-", SwingConstants.CENTER);
			labels[i].setFont(font);
			controls.add(name);
			controls.add(stepButton("◀◀", i, -5, font));
			controls.add(stepButton("◀", i, -1, font));
			controls.add(labels[i]);
			controls.add(stepButton("▶", i, 1, font));
			controls.add(stepButton("▶▶", i, 5, font));
		}
		JLabel grip = new JLabel("Greifer");
		grip.setFont(font);
		controls.add(grip);
		controls.add(gripButton("auf", 31, font));
		controls.add(gripButton("zu", 16, font));
		controls.add(new JLabel());
		controls.add(new JLabel());
		controls.add(new JLabel());
		setControlsEnabled(false);

		status.setFont(font);

		JFrame f = new JFrame("Greiferposition einstellen");
		f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		f.add(presets, BorderLayout.NORTH);
		f.add(controls, BorderLayout.CENTER);
		f.add(status, BorderLayout.SOUTH);
		f.setSize(900, 520);
		f.setAlwaysOnTop(true);
		f.setLocationRelativeTo(null);
		f.setVisible(true);
	}

	private JButton presetButton(String text, double[] p, Font font) {
		JButton b = new JButton(text);
		b.setFont(font);
		b.addActionListener(e -> {
			double[] old = pos.clone();
			System.arraycopy(p, 0, pos, 0, 5);
			if (moveTo(1500)) {
				setControlsEnabled(true);
				System.out.println("preset " + text);
			} else {
				System.arraycopy(old, 0, pos, 0, 5);
			}
		});
		return b;
	}

	private JButton stepButton(String text, int i, double step, Font font) {
		JButton b = new JButton(text);
		b.setFont(font);
		b.addActionListener(e -> {
			pos[i] += step;
			if (!moveTo(300))
				pos[i] -= step;
		});
		return b;
	}

	private JButton gripButton(String text, int mm, Font font) {
		JButton b = new JButton(text);
		b.setFont(font);
		b.addActionListener(e -> {
			robot.grab(mm);
			System.out.println("grip " + mm + " mm");
		});
		return b;
	}

	private boolean moveTo(int t) {
		boolean ok = robot.move(pos[0], pos[1], pos[2], pos[3], pos[4], t);
		if (ok) {
			for (int i = 0; i < 5; i++)
				labels[i].setText(String.format(Locale.ROOT, "%.0f", pos[i]));
			status.setForeground(Color.BLACK);
			status.setText("ok");
			System.out.println(String.format(Locale.ROOT,
					"x=%.0f y=%.0f z=%.0f aa=%.0f rot=%.0f", pos[0], pos[1], pos[2], pos[3], pos[4]));
		} else {
			status.setForeground(Color.RED);
			status.setText("nicht erreichbar oder Kollision, siehe Konsole");
		}
		return ok;
	}

	private void setControlsEnabled(boolean enabled) {
		for (Component c : controls.getComponents())
			if (c instanceof JButton)
				c.setEnabled(enabled);
	}
}
