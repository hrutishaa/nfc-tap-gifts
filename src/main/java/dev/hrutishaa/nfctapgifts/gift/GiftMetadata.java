package dev.hrutishaa.nfctapgifts.gift;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GiftMetadata(
        String shortCode,
        GiftKind kind,
        String recipientName,
        String senderName,
        boolean passphraseRequired,
        Instant createdAt,
        Instant expiresAt,
        long revealCount) {

    public static GiftMetadata from(Gift gift) {
        return new GiftMetadata(
                gift.getShortCode(),
                gift.getKind(),
                gift.getRecipientName(),
                gift.getSenderName(),
                gift.passphraseRequired(),
                gift.getCreatedAt(),
                gift.getExpiresAt(),
                gift.getRevealCount());
    }
}
