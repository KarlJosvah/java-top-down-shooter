package net;

import java.io.IOException;
import java.io.EOFException;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;

import java.net.Socket;
import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

import tools.Log;

// Messages to and from one computer, over TCP.
// Two threads wait for the network and only fill or empty the queues: the game loop uses all the
// public methods, and none of them waits.
public class Connection {
	private static final Logger LOGGER = Log.get(Connection.class);

	private static final int MAX_RECEIVED_MESSAGES = 1000;
	// Waiting to be sent: above this, the other side is stuck or far too slow
	private static final int MAX_WAITING_BYTES = 4 * 1000 * 1000;
	// Time left to the other side to read the last message
	private static final int MAX_END_MILLIS = 1000;
	private static final byte[] END = new byte[0];

	private final Socket socket;
	private final BlockingQueue<Message> received = new LinkedBlockingQueue<Message>(Connection.MAX_RECEIVED_MESSAGES);
	private final BlockingQueue<byte[]> toSend = new LinkedBlockingQueue<byte[]>();
	private final AtomicInteger waitingBytes = new AtomicInteger();
	private final Thread readerThread;
	private final Thread writerThread;

	private volatile boolean isClosed = false;

	// From a client that has just connected
	Connection(Socket socket) {
		this(socket, null, 0, 0);
	}

	// To a host. The connection opens in the background: what is sent before that waits.
	Connection(String host, int port, int timeoutMillis) {
		this(new Socket(), host, port, timeoutMillis);
	}

	private Connection(Socket socket, String host, int port, int timeoutMillis) {
		this.socket = socket;
		this.writerThread = new Thread(this::write, "net-writer");
		this.readerThread = new Thread(() -> this.read(host, port, timeoutMillis), "net-reader");
		this.writerThread.setDaemon(true);
		this.readerThread.setDaemon(true);
		this.readerThread.start();
	}

// ======================================================================================================================================================

	public void send(Message message) {
		if(this.isClosed) {
			return;
		}
		byte[] bytes = Protocol.encode(message);
		if(this.waitingBytes.addAndGet(bytes.length) > Connection.MAX_WAITING_BYTES) {
			LOGGER.warning("Connection closed, it is too slow: " + this);
			this.close();
			return;
		}
		this.toSend.add(bytes);
	}

	// Next received message, or null. Some can remain after the connection is closed.
	public Message poll() {
		return this.received.poll();
	}

	// Of the other side, once connected
	InetAddress getAddress() {
		return this.socket.getInetAddress();
	}

	public boolean isClosed() {
		return this.isClosed;
	}

	// Closes after sending what is waiting
	public void end() {
		this.toSend.add(Connection.END);
	}

	// Closes now
	public void close() {
		this.isClosed = true;
		try {
			this.socket.close();
		} catch(IOException e) {
			LOGGER.fine("Could not close " + this + ": " + e);
		}
		this.readerThread.interrupt();
		this.writerThread.interrupt();
	}

	@Override
	public String toString() {
		return String.valueOf(this.socket.getRemoteSocketAddress());
	}

// ======================================================================================================================================================

	private void read(String host, int port, int timeoutMillis) {
		try {
			if(host != null) {
				// Here and not before: finding the address of a name can take seconds
				this.socket.connect(new InetSocketAddress(host, port), timeoutMillis);
			}
			// Small messages must leave at once
			this.socket.setTcpNoDelay(true);
			this.writerThread.start();
			DataInputStream input = new DataInputStream(new BufferedInputStream(this.socket.getInputStream()));
			while(!this.isClosed) {
				// Waits when the queue is full: the other side then has to slow down
				this.received.put(Protocol.decode(Protocol.readFrame(input)));
			}
		} catch(EOFException e) {
			LOGGER.fine("Closed by the other side: " + this);
		} catch(IOException e) {
			if(!this.isClosed) {
				LOGGER.info("Connection lost with " + (host != null ? host + ":" + port : this) + ": " + e.getMessage());
			}
		} catch(InterruptedException e) {
			// Closed from here
		} finally {
			this.close();
		}
	}

	private void write() {
		try {
			DataOutputStream output = new DataOutputStream(new BufferedOutputStream(this.socket.getOutputStream()));
			while(true) {
				byte[] bytes = this.toSend.take();
				if(bytes == Connection.END) {
					output.flush();
					this.socket.shutdownOutput();
					this.readerThread.join(Connection.MAX_END_MILLIS);
					return;
				}
				Protocol.writeFrame(output, bytes);
				this.waitingBytes.addAndGet(-bytes.length);
				if(this.toSend.isEmpty()) {
					output.flush();
				}
			}
		} catch(IOException e) {
			if(!this.isClosed) {
				LOGGER.info("Could not send to " + this + ": " + e.getMessage());
			}
		} catch(InterruptedException e) {
			// Closed from here
		} finally {
			this.close();
		}
	}
}
