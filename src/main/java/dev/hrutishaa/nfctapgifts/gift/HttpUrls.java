package dev.hrutishaa.nfctapgifts.gift;

import java.net.URI;

public final class HttpUrls {

    private HttpUrls() {}

    public static String require(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Audio URL is empty.");
        }
        String value = raw.trim();
        if (value.chars().anyMatch(ch -> ch <= ' ' || ch == 0x7F)) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, "Audio URL must not contain spaces or control characters.");
        }
        URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException ex) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Audio URL is not a valid URL.");
        }
        String scheme = uri.getScheme();
        if (scheme == null || uri.getHost() == null || !(scheme.equals("http") || scheme.equals("https"))) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, "Audio URL must start with http:// or https://.");
        }
        if (uri.getUserInfo() != null) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Audio URL must not include a username.");
        }
        return value;
    }
}
