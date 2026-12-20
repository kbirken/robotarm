package org.nanosite.robotarm.examples;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Locale;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import org.nanosite.robotarm.common.IRobotArmPosControl;

/**
 * Modal dialog for correcting a grip or release position while a demo is running:
 * the demo stops at the position, the user moves the gripper with arrow buttons and
 * confirms. The confirmed position is returned and printed.
 */
public class TeachDialog {

	private static final String[] NAMES = { "x (vor)", "y (links)", "z (hoch)" };

	private final IRobotArmPosControl robot;

	public TeachDialog(IRobotArmPosControl robot) {
		this.robot = robot;
	}

	/**
	 * Let the user correct a position; blocks until confirmed.
	 *
	 * @param title what is taught, e.g. "Greifen links h3"
	 * @param pos the position {x, y, z, aa, rot}; the gripper is already there
	 * @return the corrected position
	 */
	public double[] adjust(String title, double[] pos) {
		double[] p = pos.clone();
		Font font = new Font("SansSerif", Font.PLAIN, 20);

		JDialog d = new JDialog((java.awt.Frame)null, "Einlernen: " + title, true);
		d.setAlwaysOnTop(true);

		JLabel[] labels = new JLabel[3];
		JPanel rows = new JPanel(new GridLayout(3, 4, 4, 4));
		for (int i = 0; i < 3; i++) {
			final int k = i;
			JLabel name = new JLabel(NAMES[i]);
			name.setFont(font);
			labels[i] = new JLabel(fmt(p[i]), SwingConstants.CENTER);
			labels[i].setFont(font);
			rows.add(name);
			for (double step : new double[] { -1, 1 }) {
				JButton b = new JButton(step < 0 ? "◀" : "▶");
				b.setFont(font);
				b.addActionListener(e -> {
					p[k] += step;
					if (robot.move(p[0], p[1], p[2], p[3], p[4], 300))
						labels[k].setText(fmt(p[k]));
					else
						p[k] -= step;
				});
				if (step < 0) {
					rows.add(b);
					rows.add(labels[i]);
				} else {
					rows.add(b);
				}
			}
		}

		JButton ok = new JButton("Übernehmen");
		ok.setFont(font);
		ok.addActionListener(e -> d.dispose());

		JLabel head = new JLabel(title, SwingConstants.CENTER);
		head.setFont(font);
		d.add(head, BorderLayout.NORTH);
		d.add(rows, BorderLayout.CENTER);
		d.add(ok, BorderLayout.SOUTH);
		d.setSize(520, 260);
		d.setLocationRelativeTo(null);
		d.setVisible(true);	// blocks until confirmed

		System.out.println(String.format(Locale.ROOT, "TAUGHT %s: x=%.1f y=%.1f z=%.1f aa=%.1f rot=%.1f",
				title, p[0], p[1], p[2], p[3], p[4]));
		return p;
	}

	private static String fmt(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}
}
