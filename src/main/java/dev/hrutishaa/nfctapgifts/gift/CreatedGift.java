package dev.hrutishaa.nfctapgifts.gift;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.hrutishaa.nfctapgifts.ndef.NdefDescription;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record CreatedGift(
        UUID id,
        String shortCode,
        String nfcUid,
        GiftKind kind,
        String recipientName,
        String senderName,
        String title,
        boolean passphraseRequired,
        String tapUrl,
        NdefDescription ndef) {}
