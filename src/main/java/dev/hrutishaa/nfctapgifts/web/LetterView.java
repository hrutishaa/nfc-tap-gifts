package dev.hrutishaa.nfctapgifts.web;

import dev.hrutishaa.nfctapgifts.gift.GiftContent;
import dev.hrutishaa.nfctapgifts.gift.GiftKind;
import dev.hrutishaa.nfctapgifts.gift.GiftMetadata;

public record LetterView(
        String shortCode,
        String eyebrow,
        String recipientName,
        String senderName,
        String title,
        String message,
        String audioUrl,
        boolean passphraseRequired,
        boolean open,
        String formAction) {

    public static LetterView sealed(GiftMetadata metadata, String formAction) {
        return new LetterView(
                metadata.shortCode(),
                metadata.kind().eyebrow(),
                metadata.recipientName(),
                metadata.senderName(),
                null,
                null,
                null,
                metadata.passphraseRequired(),
                false,
                formAction);
    }

    public static LetterView opened(GiftContent content, String formAction) {
        return new LetterView(
                content.shortCode(),
                content.kind().eyebrow(),
                content.recipientName(),
                content.senderName(),
                content.title(),
                content.message(),
                content.audioUrl(),
                false,
                true,
                formAction);
    }

    public String documentTitle() {
        if (!open) {
            return "A sealed note";
        }
        if (title != null && !title.isBlank()) {
            return title;
        }
        return eyebrow;
    }

    public String kindClass() {
        if (!open) {
            return "sealed";
        }
        return switch (eyebrow) {
            case "A voice" -> "voice";
            case "A wish" -> "wish";
            default -> "note";
        };
    }

    public static String kindClass(GiftKind kind) {
        return switch (kind) {
            case VOICE -> "voice";
            case WISH -> "wish";
            case NOTE -> "note";
        };
    }
}
