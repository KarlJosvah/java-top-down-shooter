package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.List;
import java.util.ArrayList;

import config.GunType;

import game.Flight;

// Sent by the host after a snapshot, on UDP: the flights of the bullets that the player can see, if there are any. They would not always fit in the snapshot.
class FlightList extends Message {
	// More would not fit in a packet. The oldest ones are left out.
	static final int MAX_FLIGHTS = 56;
	// With the number of the gun
	private static final int STOPPED_BY_OBJECT_BIT = 32;
	private static final int OVER_BIT = 64;
	private static final int FAST_BIT = 128;
	// For the age of a flight, never more than Match.REPEAT_TICKS
	private static final int PARTS_PER_TICK = 1000;

	private final int tick;
	private final List<Flight> flights;

	FlightList(int tick, List<Flight> flights) {
		this.tick = tick;
		this.flights = flights.subList(Math.max(0, flights.size() - FlightList.MAX_FLIGHTS), flights.size());
	}

	@Override
	MessageType getType() {
		return MessageType.FLIGHT_LIST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.tick);
		output.writeByte(this.flights.size());
		for(Flight flight: this.flights) {
			output.writeShort(flight.number);
			// Its age, smaller to send
			output.writeShort((int) Math.round((this.tick - flight.tick) * FlightList.PARTS_PER_TICK));
			output.writeByte(flight.gun.ordinal() | (flight.isStoppedByObject ? FlightList.STOPPED_BY_OBJECT_BIT : 0) | (flight.isOver() ? FlightList.OVER_BIT : 0) | (flight.isFast ? FlightList.FAST_BIT : 0));
			output.writeFloat((float) flight.x);
			output.writeFloat((float) flight.y);
			output.writeFloat((float) flight.angle);
			if(flight.isOver()) {
				output.writeFloat((float) flight.end);
			}
		}
	}

	static FlightList read(DataInputStream input) throws IOException {
		int tick = input.readInt();
		int nbFlights = input.readUnsignedByte();
		List<Flight> flights = new ArrayList<Flight>();
		for(int i = 0; i < nbFlights; i++) {
			int number = input.readUnsignedShort();
			double age = (double) input.readUnsignedShort() / FlightList.PARTS_PER_TICK;
			int bits = input.readUnsignedByte();
			int gun = bits & ~(FlightList.STOPPED_BY_OBJECT_BIT | FlightList.OVER_BIT | FlightList.FAST_BIT);
			if(gun >= GunType.values().length) {
				throw new IOException("unknown gun " + gun);
			}
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			double angle = Protocol.checkFinite(input.readFloat());
			double end = (bits & FlightList.OVER_BIT) != 0 ? Math.max(0, Protocol.checkFinite(input.readFloat())) : Flight.NO_END;
			flights.add(new Flight(number, tick - age, GunType.values()[gun], (bits & FlightList.FAST_BIT) != 0, x, y, angle, end, (bits & FlightList.STOPPED_BY_OBJECT_BIT) != 0));
		}
		return new FlightList(tick, flights);
	}

// ======================================================================================================================================================

	int getTick() {
		return this.tick;
	}

	List<Flight> getFlights() {
		return this.flights;
	}
}
