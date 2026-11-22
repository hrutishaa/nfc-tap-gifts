package dev.hrutishaa.nfctapgifts.gift;

import java.util.Locale;
import java.util.regex.Pattern;

public final class UidNormalizer {

    private static final Pattern HEX = Pattern.compile("^[0-9A-F]{8,20}$");

    private UidNormalizer() {}

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new GiftException(GiftException.Reason.VALIDATION, "NFC UID is empty.");
        }
        String hex = raw.replace(":", "").replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
        if ((hex.length() % 2) != 0 || !HEX.matcher(hex).matches()) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION,
                    "NFC UID must be 4 to 10 bytes of hex, for example 04:A1:B2:C3:D4:E5:F6.");
        }
        return hex;
    }
}
