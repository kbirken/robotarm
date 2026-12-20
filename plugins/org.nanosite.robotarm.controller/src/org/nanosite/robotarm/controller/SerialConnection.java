package org.nanosite.robotarm.controller;

import com.fazecast.jSerialComm.SerialPort;

/**
 * Serial connection to the SSC32 board, based on jSerialComm
 * (replaces the former RXTX implementation, which is not available on current platforms).
 */
public class SerialConnection implements ISerialConnection {
	private final String port;

	private SerialPort serialPort = null;

	private int baudrate = 115200;

	public SerialConnection (String port) {
		this.port = port;
	}

	@Override
	public boolean open() {
		serialPort = SerialPort.getCommPort(port);
		serialPort.setComPortParameters(baudrate, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
		serialPort.setComPortTimeouts(SerialPort.TIMEOUT_WRITE_BLOCKING, 0, 2000);
		if (!serialPort.openPort()) {
			System.err.println("ERROR: cannot open serial port '" + port + "'!");
			serialPort = null;
			return false;
		}
		return true;
	}

	@Override
	public void close() {
		if (serialPort!=null) {
			serialPort.closePort();
			serialPort = null;
		}
	}

	@Override
	public boolean send (String msg) {
		if (serialPort==null)
			return false;

		byte[] data = (msg + "\r").getBytes();
		if (serialPort.writeBytes(data, data.length) != data.length) {
			System.err.println("ERROR: couldn't send message '" + msg + "' to serial port!");
			return false;
		}
		return true;
	}
}
