package net;

// Client side: joins a host and talks to it. Everything happens in tick, called by the game loop.
public class Client {
	public enum State {
		CONNECTING,
		JOINED,
		// The host answered no: see getRefusal
		REFUSED,
		// The host did not answer, or is not this game
		FAILED,
		// The connection was lost after joining
		DISCONNECTED
	}

	private final Connection connection;
	private final double timeoutSecond;

	private State state = State.CONNECTING;
	private double waitedSecond = 0;
	private int playerId = 0;
	private JoinRefused refusal = null;

	// color: 0xRRGGBB
	public Client(String host, int port, double timeoutSecond, String name, int color) {
		this.timeoutSecond = timeoutSecond;
		this.connection = new Connection(host, port, Math.max(1, (int) (timeoutSecond * 1000)));
		this.connection.send(new JoinRequest(name, color));
	}

// ======================================================================================================================================================

	public void tick(double elapsedSecond) {
		if(this.state != State.CONNECTING && this.state != State.JOINED) {
			return;
		}
		// Read before the messages: the last ones can arrive just before it closes
		boolean isClosed = this.connection.isClosed();
		Message message = null;
		while((message = this.connection.poll()) != null) {
			this.handle(message);
		}
		if(this.state == State.CONNECTING) {
			this.waitedSecond += elapsedSecond;
			if(isClosed || this.waitedSecond > this.timeoutSecond) {
				this.stop(State.FAILED);
			}
		} else if(this.state == State.JOINED && isClosed) {
			this.stop(State.DISCONNECTED);
		}
	}

	private void handle(Message message) {
		if(this.state == State.CONNECTING && message instanceof JoinAccepted) {
			this.playerId = ((JoinAccepted) message).getPlayerId();
			this.state = State.JOINED;
		} else if(this.state == State.CONNECTING && message instanceof JoinRefused) {
			this.refusal = (JoinRefused) message;
			this.stop(State.REFUSED);
		} else if(this.state == State.CONNECTING) {
			this.stop(State.FAILED);
		} else if(this.state == State.JOINED) {
			// TODO Phase 2: the state of the match. For now, nothing is expected here.
			this.stop(State.DISCONNECTED);
		}
	}

	private void stop(State newState) {
		this.state = newState;
		this.connection.close();
	}

// ======================================================================================================================================================

	public State getState() {
		return this.state;
	}

	// Given by the host once joined
	public int getPlayerId() {
		return this.playerId;
	}

	// Null if not refused
	public JoinRefused getRefusal() {
		return this.refusal;
	}

	public void close() {
		if(this.state == State.CONNECTING) {
			// Do not join just to leave
			this.connection.close();
		} else {
			this.connection.end();
		}
	}
}
