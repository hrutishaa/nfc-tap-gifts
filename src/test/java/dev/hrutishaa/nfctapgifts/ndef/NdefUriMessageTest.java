package dev.hrutishaa.nfctapgifts.ndef;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.hrutishaa.nfctapgifts.gift.GiftException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class NdefUriMessageTest {

    @Test
    void encodesHttpsUriRecordAndType2Tlv() {
        String uri = "https://gifts.example/g/KEEPSAKE";
        byte[] message = NdefUriMessage.record(uri);

        assertEquals((byte) 0xD1, message[0]);
        assertEquals((byte) 0x01, message[1]);
        assertEquals((byte) 0x19, message[2]);
        assertEquals((byte) 'U', message[3]);
        assertEquals((byte) 0x04, message[4]);
        assertEquals("gifts.example/g/KEEPSAKE", new String(message, 5, message.length - 5, StandardCharsets.US_ASCII));
        assertEquals("D10119550467696674732E6578616D706C652F672F4B45455053414B45", NdefUriMessage.hex(message));

        byte[] tlv = NdefUriMessage.tlv(message);
        assertEquals((byte) 0x03, tlv[0]);
        assertEquals((byte) message.length, tlv[1]);
        assertEquals((byte) 0xFE, tlv[tlv.length - 1]);
        assertEquals("031DD10119550467696674732E6578616D706C652F672F4B45455053414B45FE", NdefUriMessage.hex(tlv));

        NdefDescription description = NdefUriMessage.describe(uri);
        assertTrue(description.fitsNtag213());
        assertEquals(29, description.messageLength());
    }

    @Test
    void choosesTheShortestWellKnownPrefix() {
        byte[] httpsWww = NdefUriMessage.record("https://www.example.com/g/KEEPSAKE");
        assertEquals((byte) 0x02, httpsWww[4]);
        assertEquals("example.com/g/KEEPSAKE", new String(httpsWww, 5, httpsWww.length - 5, StandardCharsets.US_ASCII));

        byte[] http = NdefUriMessage.record("http://example.com/g/KEEPSAKE");
        assertEquals((byte) 0x03, http[4]);
    }

    @Test
    void usesALongRecordWhenThePayloadExceeds255Bytes() {
        String uri = "https://" + "a".repeat(255);
        byte[] message = NdefUriMessage.record(uri);
        assertEquals((byte) 0xC1, message[0]);
        byte[] tlv = NdefUriMessage.tlv(message);
        assertArrayEquals(new byte[] {0x03, (byte) 0xFF}, new byte[] {tlv[0], tlv[1]});
        assertFalse(NdefUriMessage.describe(uri).fitsNtag213());
    }

    @Test
    void rejectsNonHttpUris() {
        assertThrows(GiftException.class, () -> NdefUriMessage.describe("ftp://example.com/g/KEEPSAKE"));
        assertThrows(GiftException.class, () -> NdefUriMessage.describe("javascript:alert(1)"));
    }
}
