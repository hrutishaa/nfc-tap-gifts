package dev.hrutishaa.nfctapgifts.ndef;

public record NdefDescription(
        String uri,
        String messageHex,
        String tlvHex,
        int messageLength,
        int tlvLength,
        boolean fitsNtag213,
        String note) {}
