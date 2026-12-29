package net;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertEquals;

import java.io.IOException;

import java.util.Arrays;
import java.util.Random;

import org.junit.Test;

import game.MapSize;

public class ProtocolTest {
	private static void checkRefused(byte[] bytes) {
		try {
			Protocol.decode(bytes);
		} catch(IOException e) {
			return;
		}
		fail("Accepted: " + Arrays.toString(bytes));
	}

// ======================================================================================================================================================

	@Test
	public void messagesAreTheSameAfterTheNetwork() throws Exception {
		JoinRequest request = (JoinRequest) Protocol.decode(Protocol.encode(new JoinRequest("Zo\u00E9 \u4E2D", 0x37C2FF)));
		assertEquals("Zo\u00E9 \u4E2D", request.getName());
		assertEquals(0x37C2FF, request.getColor());
		assertEquals(Protocol.VERSION, request.getVersion());

		assertEquals(1234567, ((JoinAccepted) Protocol.decode(Protocol.encode(new JoinAccepted(1234567)))).getPlayerId());

		for(JoinRefused.Reason reason: JoinRefused.Reason.values()) {
			JoinRefused refused = (JoinRefused) Protocol.decode(Protocol.encode(new JoinRefused(reason)));
			assertEquals(reason, refused.getReason());
			assertEquals(Protocol.VERSION, refused.getHostVersion());
		}
	}

	@Test
	public void joinMessagesKeepTheirBytesInEveryVersion() {
		// If this fails, the other versions of the game cannot be told why they are refused
		assertEquals("[0, 76, 65, 78, 83, 0, 0, 0, 9", Arrays.toString(Protocol.encode(new JoinRequest(9, "A", 1))).substring(0, 30));
		assertEquals("[1, 0, 0, 0, " + Protocol.VERSION + ", 0]", Arrays.toString(Protocol.encode(new JoinRefused(JoinRefused.Reason.OTHER_VERSION))));
		assertEquals("[3, 76, 65, 78, 83]", Arrays.toString(Protocol.encode(new ServerQuery())));
		byte[] info = Protocol.encode(new ServerInfo(9, 7, 258, 1, 1, new ServerSettings("A", 1, MapSize.SMALL)));
		assertEquals("[4, 76, 65, 78, 83, 0, 0, 0, 9, 0, 0, 0, 0, 0, 0, 0, 7, 0, 1, 65, 1, 2]", Arrays.toString(Arrays.copyOf(info, 22)));
	}

	@Test
	public void requestOfAnotherVersionCanHaveAnotherContent() throws Exception {
		byte[] bytes = {0, 76, 65, 78, 83, 0, 0, 0, 99, 1, 2, 3};
		assertEquals(99, ((JoinRequest) Protocol.decode(bytes)).getVersion());
		assertEquals(99, ((JoinRequest) Protocol.decode(Arrays.copyOf(bytes, 9))).getVersion());
	}

	@Test
	public void cutOrTooLongMessagesAreRefused() {
		for(Message message: new Message[] {new JoinRequest("Bob", 1), new JoinAccepted(1), new JoinRefused(JoinRefused.Reason.INVALID_REQUEST), new ServerQuery(), new ServerInfo(Protocol.VERSION, 1, 2, 3, 4, new ServerSettings("Test", 5, MapSize.LARGE))}) {
			byte[] bytes = Protocol.encode(message);
			for(int length = 0; length < bytes.length; length++) {
				ProtocolTest.checkRefused(Arrays.copyOf(bytes, length));
			}
			ProtocolTest.checkRefused(Arrays.copyOf(bytes, bytes.length + 1));
		}
	}

	@Test
	public void randomBytesOnlyGiveIOExceptions() {
		Random random = new Random(1);
		for(int i = 0; i < 200000; i++) {
			byte[] bytes = new byte[random.nextInt(40)];
			random.nextBytes(bytes);
			if(bytes.length > 9 && i % 2 == 0) {
				// Also after a good start
				System.arraycopy(new byte[] {0, 76, 65, 78, 83, 0, 0, 0, Protocol.VERSION}, 0, bytes, 0, 9);
			}
			try {
				Protocol.decode(bytes);
			} catch(IOException e) {
				// Expected most of the time
			}
		}
	}
}
