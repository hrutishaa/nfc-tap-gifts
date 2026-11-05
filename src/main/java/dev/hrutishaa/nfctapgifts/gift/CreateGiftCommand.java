package dev.hrutishaa.nfctapgifts.gift;

import java.time.Instant;

public record CreateGiftCommand(
        String recipientName,
        String senderName,
        String title,
        String message,
        String audioUrl,
        String nfcUid,
        String passphrase,
        GiftKind kind,
        Instant expiresAt) {}
