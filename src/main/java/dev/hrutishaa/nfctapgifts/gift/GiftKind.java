package dev.hrutishaa.nfctapgifts.gift;

public enum GiftKind {
    NOTE,
    VOICE,
    WISH;

    public String eyebrow() {
        return switch (this) {
            case NOTE -> "A letter";
            case VOICE -> "A voice";
            case WISH -> "A wish";
        };
    }
}
