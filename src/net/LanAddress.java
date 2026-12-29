package net;

import java.net.InetAddress;
import java.net.Inet4Address;
import java.net.SocketException;
import java.net.NetworkInterface;

import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.logging.Logger;

import tools.Log;

// Address of a server, as the players write it: 192.168.1.20, or 192.168.1.20:46251 if its port is not the usual one
public class LanAddress {
	private static final Logger LOGGER = Log.get(LanAddress.class);

	public static final int MAX_LENGTH = 21;
	private static final Pattern FORMAT = Pattern.compile("(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})(?::(\\d{1,5}))?");

	private final String host;
	private final int port;

	private LanAddress(String host, int port) {
		this.host = host;
		this.port = port;
	}

// ======================================================================================================================================================

	// Null if the text is not a full address. Java would accept 192.168.1, and connect to another computer.
	public static LanAddress parse(String text, int usualPort) {
		Matcher matcher = LanAddress.FORMAT.matcher(text.trim());
		if(!matcher.matches()) {
			return null;
		}
		List<String> numbers = new ArrayList<String>();
		for(int i = 1; i <= 4; i++) {
			int number = Integer.parseInt(matcher.group(i));
			if(number > 255) {
				return null;
			}
			numbers.add(String.valueOf(number));
		}
		int port = matcher.group(5) != null ? Integer.parseInt(matcher.group(5)) : usualPort;
		if(port < 1 || port > 65535) {
			return null;
		}
		return new LanAddress(String.join(".", numbers), port);
	}

	public static boolean isAddressCharacter(char character) {
		return character >= '0' && character <= '9' || character == '.' || character == ':';
	}

	// What the other players can type to join a server of this computer. Several if it is on several networks.
	public static List<String> getOwnAddresses(int port, int usualPort, boolean isOnlyThisComputer) {
		List<String> result = new ArrayList<String>();
		String end = port == usualPort ? "" : ":" + port;
		if(isOnlyThisComputer) {
			result.add("127.0.0.1" + end);
			return result;
		}
		try {
			for(NetworkInterface network: Collections.list(NetworkInterface.getNetworkInterfaces())) {
				if(!network.isUp() || network.isLoopback()) {
					continue;
				}
				for(InetAddress address: Collections.list(network.getInetAddresses())) {
					// A link-local address (169.254...) means that the network gave none
					if(address instanceof Inet4Address && !address.isLinkLocalAddress()) {
						result.add(address.getHostAddress() + end);
					}
				}
			}
		} catch(SocketException e) {
			LOGGER.warning("Could not list the networks: " + e);
		}
		return result;
	}

// ======================================================================================================================================================

	public String getHost() {
		return this.host;
	}

	public int getPort() {
		return this.port;
	}
}
