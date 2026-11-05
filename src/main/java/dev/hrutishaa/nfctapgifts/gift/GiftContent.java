package dev.hrutishaa.nfctapgifts.gift;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GiftContent(
        String shortCode,
        GiftKind kind,
        String recipientName,
        String senderName,
        String title,
        String message,
        String audioUrl,
        Instant createdAt,
        long revealCount) {

    public static GiftContent from(Gift gift) {
        return new GiftContent(
                gift.getShortCode(),
                gift.getKind(),
                gift.getRecipientName(),
                gift.getSenderName(),
                gift.getTitle(),
                gift.getMessage(),
                gift.getAudioUrl(),
                gift.getCreatedAt(),
                gift.getRevealCount());
    }
}
