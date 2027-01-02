package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import java.util.Set;
import java.util.EnumSet;

import game.Weapon;
import game.PickupType;

import config.GunType;
import config.EffectType;
import config.AccessoryType;
import config.ThrowableType;

// Messages as bytes: the type on one byte, then the content.
// On TCP, their length comes first, on 4 bytes.
public class Protocol {
	// To increase at each change of the messages. Only players with the same version can play together.
	public static final int VERSION = 30;

	// "LANS": tells that the other side is this game, and not another program
	static final int MARK = 0x4C414E53;

	// On UDP: bigger packets can be cut on the way
	static final int MAX_PACKET_BYTES = 1200;
	static final int MAX_MESSAGE_BYTES = 100 * 1000;

	private static final int NO_WEAPON = 255;

// ======================================================================================================================================================

	static byte[] encode(Message message) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try(DataOutputStream output = new DataOutputStream(bytes)) {
			output.writeByte(message.getType().ordinal());
			message.write(output);
		} catch(IOException e) {
			// Nothing to write to: only a text that is too long can do this
			throw new IllegalArgumentException("Message that cannot be sent: " + message.getType(), e);
		}
		return bytes.toByteArray();
	}

	// The bytes come from another computer: anything wrong in them is an IOException
	static Message decode(byte[] bytes) throws IOException {
		try(DataInputStream input = new DataInputStream(new ByteArrayInputStream(bytes))) {
			int type = input.readUnsignedByte();
			MessageType[] types = MessageType.values();
			if(type >= types.length) {
				throw new IOException("unknown message type " + type);
			}
			Message result = types[type].reader.read(input);
			if(input.available() > 0) {
				throw new IOException(input.available() + " bytes too many in " + types[type]);
			}
			return result;
		}
	}

// ======================================================================================================================================================

	static void checkMark(DataInputStream input) throws IOException {
		if(input.readInt() != Protocol.MARK) {
			throw new IOException("not from this game");
		}
	}

	static GunType readGunType(DataInputStream input) throws IOException {
		int number = input.readUnsignedByte();
		if(number >= GunType.values().length) {
			throw new IOException("unknown gun " + number);
		}
		return GunType.values()[number];
	}

	static AccessoryType readAccessoryType(DataInputStream input) throws IOException {
		int number = input.readUnsignedByte();
		if(number >= AccessoryType.values().length) {
			throw new IOException("unknown accessory " + number);
		}
		return AccessoryType.values()[number];
	}

	// One bit for each of them
	static void writeAccessories(DataOutputStream output, Set<AccessoryType> accessories) throws IOException {
		int bits = 0;
		for(AccessoryType type: accessories) {
			bits |= 1 << type.ordinal();
		}
		output.writeByte(bits);
	}

	static Set<AccessoryType> readAccessories(DataInputStream input) throws IOException {
		int bits = input.readUnsignedByte();
		if(bits >> AccessoryType.values().length != 0) {
			throw new IOException("unknown accessories " + bits);
		}
		Set<AccessoryType> result = EnumSet.noneOf(AccessoryType.class);
		for(AccessoryType type: AccessoryType.values()) {
			if((bits & 1 << type.ordinal()) != 0) {
				result.add(type);
			}
		}
		return result;
	}

	static EffectType readEffectType(DataInputStream input) throws IOException {
		return Protocol.getEffectType(input.readUnsignedByte());
	}

	static EffectType getEffectType(int number) throws IOException {
		if(number >= EffectType.values().length) {
			throw new IOException("unknown effect " + number);
		}
		return EffectType.values()[number];
	}

	static ThrowableType getThrowableType(int number) throws IOException {
		if(number >= ThrowableType.values().length) {
			throw new IOException("unknown throwable " + number);
		}
		return ThrowableType.values()[number];
	}

	// weapon: or null
	static void writeWeapon(DataOutputStream output, Weapon weapon) throws IOException {
		output.writeByte(weapon == null ? Protocol.NO_WEAPON : weapon.getNumber());
	}

	static Weapon readWeapon(DataInputStream input) throws IOException {
		int number = input.readUnsignedByte();
		if(number != Protocol.NO_WEAPON && Weapon.get(number) == null) {
			throw new IOException("unknown weapon " + number);
		}
		return Weapon.get(number);
	}

	static PickupType readPickupType(DataInputStream input) throws IOException {
		int number = input.readUnsignedByte();
		if(number >= PickupType.values().length) {
			throw new IOException("unknown pickup " + number);
		}
		return PickupType.values()[number];
	}

	static double checkFinite(double number) throws IOException {
		if(Double.isNaN(number) || Double.isInfinite(number)) {
			throw new IOException("number that is not valid");
		}
		return number;
	}

	static void writeFrame(DataOutputStream output, byte[] bytes) throws IOException {
		output.writeInt(bytes.length);
		output.write(bytes);
	}

	static byte[] readFrame(DataInputStream input) throws IOException {
		int length = input.readInt();
		if(length < 1 || length > Protocol.MAX_MESSAGE_BYTES) {
			throw new IOException("message of " + length + " bytes");
		}
		byte[] result = input.readNBytes(length);
		if(result.length < length) {
			throw new IOException("message cut in the middle");
		}
		return result;
	}
}
