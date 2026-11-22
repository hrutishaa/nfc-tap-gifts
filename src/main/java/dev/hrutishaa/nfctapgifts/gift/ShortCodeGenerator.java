package dev.hrutishaa.nfctapgifts.gift;

import java.security.SecureRandom;

public final class ShortCodeGenerator {

    public static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SecureRandom random = new SecureRandom();

    public String next(int length) {
        if (length < 1) {
            throw new IllegalArgumentException("Code length must be positive.");
        }
        StringBuilder builder = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            builder.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return builder.toString();
    }
}
