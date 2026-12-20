package org.nanosite.robotarm.examples;

import org.nanosite.robotarm.controller.SSC32;
import org.nanosite.robotarm.controller.SerialConnection;

/**
 * Minimal hardware test: moves the arm to its parking position and closes the connection.
 */
public class ParkTest {

	public static void main(String[] args) {
		String port = args.length > 0 ? args[0] : "/dev/cu.usbserial-FTF7AJ8S";
		SerialConnection serial = new SerialConnection(port);
		if (!serial.open()) {
			System.err.println("ERROR: serial connection could not be opened, aborting!");
			System.exit(1);
		}
		System.out.println("Moving to parking position...");
		// shutdown() moves to pre-parking and parking position, then closes the port
		new SSC32(serial).shutdown();
		System.out.println("Done.");
	}
}
