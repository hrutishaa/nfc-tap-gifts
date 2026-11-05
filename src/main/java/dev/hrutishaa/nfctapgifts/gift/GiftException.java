package dev.hrutishaa.nfctapgifts.gift;

public class GiftException extends RuntimeException {

    public enum Reason {
        NOT_FOUND,
        BAD_PASSPHRASE,
        CONFLICT,
        VALIDATION,
        EXPIRED,
        UNAUTHORIZED
    }

    private final Reason reason;

    public GiftException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
