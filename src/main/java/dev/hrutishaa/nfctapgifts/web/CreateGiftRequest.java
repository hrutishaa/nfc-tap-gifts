package dev.hrutishaa.nfctapgifts.web;

import dev.hrutishaa.nfctapgifts.gift.GiftKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record CreateGiftRequest(
        @NotBlank @Size(max = 80) String recipientName,
        @NotBlank @Size(max = 80) String senderName,
        @Size(max = 120) String title,
        @Size(max = 4000) String message,
        @Size(max = 500) String audioUrl,
        @Size(max = 80) String nfcUid,
        @Size(max = 80) String passphrase,
        @NotNull GiftKind kind,
        Instant expiresAt) {}
