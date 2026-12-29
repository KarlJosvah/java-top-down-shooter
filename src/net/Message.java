package net;

import java.io.IOException;
import java.io.DataOutputStream;

// What a host and a client send to each other. It never changes once created: several threads use it.
public abstract class Message {
	abstract MessageType getType();
	abstract void write(DataOutputStream output) throws IOException;
}
