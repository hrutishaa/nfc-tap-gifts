package dev.hrutishaa.nfctapgifts.ndef;

import dev.hrutishaa.nfctapgifts.gift.GiftException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * NFC Forum Well Known URI record (TNF 0x01, type {@code U}) and the Type 2 TLV wrapper an
 * NTAG213 expects around that message.
 *
 * <p>Prefix codes are the ones a phone uses to expand a short URI record: {@code 0x01}
 * http://www. {@code 0x02} https://www. {@code 0x03} http:// {@code 0x04} https://.
 */
public final class NdefUriMessage {

    public static final int NTAG213_NDEF_MESSAGE_MAX = 137;
    public static final int NTAG213_USER_MEMORY = 144;

    private record Prefix(int code, String text) {}

    private static final List<Prefix> PREFIXES = List.of(
            new Prefix(0x02, "https://www."),
            new Prefix(0x01, "http://www."),
            new Prefix(0x04, "https://"),
            new Prefix(0x03, "http://"));

    private NdefUriMessage() {}

    public static NdefDescription describe(String uri) {
        byte[] message = record(uri);
        byte[] wrapped = tlv(message);
        boolean fits = message.length <= NTAG213_NDEF_MESSAGE_MAX && wrapped.length <= NTAG213_USER_MEMORY;
        String note = fits
                ? "This URI record fits in NTAG213 user memory (144 bytes; NXP publishes 137 bytes of NDEF)."
                : "This URI record is too large for an NTAG213. Shorten PUBLIC_BASE_URL.";
        return new NdefDescription(uri, hex(message), hex(wrapped), message.length, wrapped.length, fits, note);
    }

    public static byte[] record(String uri) {
        String value = requireHttpUri(uri);
        Prefix prefix = selectPrefix(value);
        byte[] rest = value.substring(prefix.text().length()).getBytes(StandardCharsets.US_ASCII);
        int payloadLength = 1 + rest.length;
        boolean shortRecord = payloadLength < 256;
        int header = 0b1100_0001;
        if (shortRecord) {
            header |= 0b0001_0000;
        }
        byte[] lengthBytes = shortRecord
                ? new byte[] {(byte) payloadLength}
                : new byte[] {
                    (byte) ((payloadLength >>> 24) & 0xFF),
                    (byte) ((payloadLength >>> 16) & 0xFF),
                    (byte) ((payloadLength >>> 8) & 0xFF),
                    (byte) (payloadLength & 0xFF)
                };
        byte[] message = new byte[1 + 1 + lengthBytes.length + 1 + payloadLength];
        int cursor = 0;
        message[cursor++] = (byte) header;
        message[cursor++] = 0x01;
        System.arraycopy(lengthBytes, 0, message, cursor, lengthBytes.length);
        cursor += lengthBytes.length;
        message[cursor++] = (byte) 'U';
        message[cursor++] = (byte) prefix.code();
        System.arraycopy(rest, 0, message, cursor, rest.length);
        return message;
    }

    public static byte[] tlv(byte[] ndefMessage) {
        if (ndefMessage.length < 0xFF) {
            byte[] out = new byte[ndefMessage.length + 3];
            out[0] = 0x03;
            out[1] = (byte) ndefMessage.length;
            System.arraycopy(ndefMessage, 0, out, 2, ndefMessage.length);
            out[out.length - 1] = (byte) 0xFE;
            return out;
        }
        byte[] out = new byte[ndefMessage.length + 5];
        out[0] = 0x03;
        out[1] = (byte) 0xFF;
        out[2] = (byte) ((ndefMessage.length >>> 8) & 0xFF);
        out[3] = (byte) (ndefMessage.length & 0xFF);
        System.arraycopy(ndefMessage, 0, out, 4, ndefMessage.length);
        out[out.length - 1] = (byte) 0xFE;
        return out;
    }

    public static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(Character.forDigit((value >>> 4) & 0xF, 16));
            builder.append(Character.forDigit(value & 0xF, 16));
        }
        return builder.toString().toUpperCase(Locale.ROOT);
    }

    private static Prefix selectPrefix(String uri) {
        for (Prefix prefix : PREFIXES) {
            if (uri.startsWith(prefix.text())) {
                return prefix;
            }
        }
        throw new GiftException(
                GiftException.Reason.VALIDATION, "The tap URL must start with http:// or https://.");
    }

    private static String requireHttpUri(String uri) {
        if (uri == null || uri.isBlank()) {
            throw new GiftException(GiftException.Reason.VALIDATION, "The tap URL is empty.");
        }
        String value = uri.trim();
        if (value.chars().anyMatch(ch -> ch < 0x20 || ch > 0x7E)) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, "The tap URL must be printable ASCII.");
        }
        URI parsed;
        try {
            parsed = URI.create(value);
        } catch (IllegalArgumentException ex) {
            throw new GiftException(GiftException.Reason.VALIDATION, "The tap URL is not a valid URL.");
        }
        String scheme = parsed.getScheme();
        if (scheme == null
                || parsed.getHost() == null
                || !(scheme.equals("http") || scheme.equals("https"))) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, "The tap URL must start with http:// or https://.");
        }
        return value;
    }
}
