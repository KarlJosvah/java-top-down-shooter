package net;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.List;

import org.junit.Test;

public class LanAddressTest {
	private static void check(String text, String host, int port) {
		LanAddress address = LanAddress.parse(text, 46250);
		assertNotNull(text, address);
		assertEquals(host, address.getHost());
		assertEquals(port, address.getPort());
	}

// ======================================================================================================================================================

	@Test
	public void addressesAreRead() {
		LanAddressTest.check("192.168.1.20", "192.168.1.20", 46250);
		LanAddressTest.check(" 192.168.1.20 ", "192.168.1.20", 46250);
		LanAddressTest.check("10.0.0.1:46251", "10.0.0.1", 46251);
		LanAddressTest.check("255.255.255.255:65535", "255.255.255.255", 65535);
		LanAddressTest.check("192.168.001.020", "192.168.1.20", 46250);
		assertEquals(LanAddress.MAX_LENGTH, "255.255.255.255:65535".length());
	}

	@Test
	public void otherTextsAreRefused() {
		for(String text: new String[] {"", ".", "192.168.1", "192.168.1.", "192.168.1.256", "1.2.3.4.5", "1.2.3.4:", "1.2.3.4:0", "1.2.3.4:65536", "1.2.3.4:5:6", "bob", "1..2.3", "3232235796", "1.2.3.4 5"}) {
			assertNull(text, LanAddress.parse(text, 46250));
		}
	}

	@Test
	public void ownAddressesCanBeTyped() {
		assertEquals(List.of("127.0.0.1"), LanAddress.getOwnAddresses(46250, 46250, true));
		assertEquals(List.of("127.0.0.1:46251"), LanAddress.getOwnAddresses(46251, 46250, true));
		for(String address: LanAddress.getOwnAddresses(46251, 46250, false)) {
			assertEquals(46251, LanAddress.parse(address, 46250).getPort());
		}
	}
}
