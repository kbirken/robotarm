package org.nanosite.robotarm.examples;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

import org.nanosite.robotarm.common.DirectMotion;
import org.nanosite.robotarm.common.InverseKinematicsControl;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Keeps the serial connection to the arm open and executes commands received on a local TCP port,
 * so that step-by-step positioning (e.g. camera-guided) does not pay for a JVM start and a
 * connection setup per step.
 *
 * One command per line, several commands per connection are executed in order; the answer to each
 * is "OK" or "ERR <reason>":
 *   move <x> <y> <z> <aa> <rot> [t]   move the gripper (t in ms, default 1000), waits until done
 *   grip <mm>                         open the gripper to the given width
 *   wait <ms>                         pause
 *   park                              move to the parking position (connection stays open)
 *   quit                              park, close the connection and exit
 *
 * Usage: ArmServer [port]   (default 7654, bound to localhost only)
 */
public class ArmServer {

	public static void main(String[] args) throws Exception {
		int port = args.length > 0 ? Integer.parseInt(args[0]) : 7654;

		SerialConnection serial = new SerialConnection("/dev/cu.usbserial-FTF7AJ8S");
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		InverseKinematicsControl robot = new InverseKinematicsControl(
				RobotArmApplication.createRobotArmPhysical(serial, false), false);
		robot.setMotionStrategy(new DirectMotion());

		try (ServerSocket server = new ServerSocket(port, 1, InetAddress.getLoopbackAddress())) {
			System.out.println("ArmServer listening on localhost:" + port);
			while (true) {
				try (Socket client = server.accept();
						BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));
						PrintWriter out = new PrintWriter(client.getOutputStream(), true)) {
					String line;
					while ((line = in.readLine()) != null) {
						line = line.trim();
						if (line.isEmpty())
							continue;
						String answer = execute(robot, line);
						System.out.println(line + " -> " + answer);
						out.println(answer);
						if (line.equals("quit")) {
							return;
						}
					}
				} catch (java.io.IOException e) {
					System.out.println("client connection lost: " + e.getMessage());
				}
			}
		}
	}

	private static String execute(InverseKinematicsControl robot, String line) {
		String[] a = line.split("\\s+");
		try {
			switch (a[0]) {
			case "move":
				if (a.length < 6)
					return "ERR usage: move x y z aa rot [t]";
				int t = a.length > 6 ? Integer.parseInt(a[6]) : 1000;
				return robot.move(num(a[1]), num(a[2]), num(a[3]), num(a[4]), num(a[5]), t)
						? "OK" : "ERR not reachable";
			case "grip":
				return robot.grab(Integer.parseInt(a[1])) ? "OK" : "ERR grip failed";
			case "wait":
				robot.delay(Integer.parseInt(a[1]));
				return "OK";
			case "park":
				return robot.reset() ? "OK" : "ERR park failed";
			case "quit":
				// moves to the parking position and closes the port
				robot.shutdown();
				return "OK";
			default:
				return "ERR unknown command " + a[0];
			}
		} catch (RuntimeException e) {
			return "ERR " + e;
		}
	}

	private static double num(String s) {
		return Double.parseDouble(s);
	}
}
