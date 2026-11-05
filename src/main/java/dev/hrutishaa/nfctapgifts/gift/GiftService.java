package dev.hrutishaa.nfctapgifts.gift;

import dev.hrutishaa.nfctapgifts.config.AppProperties;
import dev.hrutishaa.nfctapgifts.ndef.NdefDescription;
import dev.hrutishaa.nfctapgifts.ndef.NdefUriMessage;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GiftService {

    private static final Logger log = LoggerFactory.getLogger(GiftService.class);
    private static final Pattern CODE = Pattern.compile("^[" + ShortCodeGenerator.ALPHABET + "]{6,12}$");

    private final GiftRepository gifts;
    private final PasswordEncoder passwords;
    private final ShortCodeGenerator codes;
    private final AppProperties properties;
    private final Clock clock;

    public GiftService(
            GiftRepository gifts,
            PasswordEncoder passwords,
            ShortCodeGenerator codes,
            AppProperties properties,
            Clock clock) {
        this.gifts = gifts;
        this.passwords = passwords;
        this.codes = codes;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public CreatedGift create(CreateGiftCommand command) {
        return store(command, newCode());
    }

    @Transactional
    CreatedGift createWithCode(CreateGiftCommand command, String shortCode) {
        String code = normalizeCode(shortCode);
        if (gifts.existsByShortCode(code)) {
            throw new GiftException(GiftException.Reason.CONFLICT, "That short code is already in use.");
        }
        return store(command, code);
    }

    @Transactional(readOnly = true)
    public GiftMetadata metadataByCode(String shortCode) {
        return GiftMetadata.from(requireByCode(shortCode));
    }

    @Transactional(readOnly = true)
    public GiftMetadata metadataByUid(String rawUid) {
        return GiftMetadata.from(requireByUid(rawUid));
    }

    @Transactional
    public GiftContent openByCode(String shortCode, String passphrase) {
        return reveal(requireByCode(shortCode), passphrase);
    }

    @Transactional
    public GiftContent openByUid(String rawUid, String passphrase) {
        return reveal(requireByUid(rawUid), passphrase);
    }

    @Transactional
    public NfcBinding bindUid(String shortCode, String rawUid) {
        Gift gift = requireByCode(shortCode);
        String uid = UidNormalizer.normalize(rawUid);
        gifts.findByNfcUid(uid).ifPresent(other -> {
            if (!other.getId().equals(gift.getId())) {
                throw new GiftException(
                        GiftException.Reason.CONFLICT, "That NFC UID is already bound to another gift.");
            }
        });
        gift.bindUid(uid);
        return new NfcBinding(gift.getShortCode(), uid, "/u/" + uid);
    }

    @Transactional(readOnly = true)
    public CreatedGift describe(String shortCode) {
        Gift gift = requireByCode(shortCode);
        return toCreated(gift, ndefFor(gift.getShortCode()));
    }

    private CreatedGift store(CreateGiftCommand command, String shortCode) {
        Prepared prepared = prepare(command);
        Gift gift = Gift.create(
                UUID.randomUUID(),
                shortCode,
                prepared.nfcUid(),
                prepared.kind(),
                prepared.recipientName(),
                prepared.senderName(),
                prepared.title(),
                prepared.message(),
                prepared.audioUrl(),
                prepared.passphraseHash(),
                clock.instant(),
                prepared.expiresAt());
        gifts.save(gift);
        log.info("Created gift {} kind {}", gift.getShortCode(), gift.getKind());
        return toCreated(gift, ndefFor(shortCode));
    }

    private Prepared prepare(CreateGiftCommand command) {
        if (command.kind() == null) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Choose a letter, a voice, or a wish.");
        }
        String recipient = required(command.recipientName(), "Recipient name", 80);
        String sender = required(command.senderName(), "Sender name", 80);
        String title = optional(command.title(), "Title", 120);
        String message = optional(command.message(), "Message", 4000);
        String audio = command.audioUrl() == null || command.audioUrl().isBlank()
                ? null
                : HttpUrls.require(limit(command.audioUrl().trim(), "Audio URL", 500));
        if ((command.kind() == GiftKind.NOTE || command.kind() == GiftKind.WISH) && message == null) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Write the letter or the wish.");
        }
        if (command.kind() == GiftKind.VOICE && audio == null) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, "A voice gift needs an http(s) audio URL.");
        }
        String passphrase = optional(command.passphrase(), "Passphrase", 80);
        String passphraseHash = null;
        if (passphrase != null) {
            if (passphrase.length() < 4) {
                throw new GiftException(
                        GiftException.Reason.VALIDATION, "Passphrase must be at least 4 characters.");
            }
            passphraseHash = passwords.encode(passphrase);
        }
        String uid = null;
        if (command.nfcUid() != null && !command.nfcUid().isBlank()) {
            uid = UidNormalizer.normalize(command.nfcUid());
            if (gifts.existsByNfcUid(uid)) {
                throw new GiftException(
                        GiftException.Reason.CONFLICT, "That NFC UID is already bound to another gift.");
            }
        }
        Instant expiresAt = command.expiresAt();
        if (expiresAt != null && !expiresAt.isAfter(clock.instant())) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Expiry must be in the future.");
        }
        return new Prepared(recipient, sender, title, message, audio, uid, passphraseHash, command.kind(), expiresAt);
    }

    private GiftContent reveal(Gift gift, String passphrase) {
        if (gift.passphraseRequired()) {
            String presented = passphrase == null ? "" : passphrase.trim();
            if (!passwords.matches(presented, gift.getPassphraseHash())) {
                throw new GiftException(
                        GiftException.Reason.BAD_PASSPHRASE, "That passphrase does not open this note.");
            }
        }
        gift.recordReveal();
        return GiftContent.from(gift);
    }

    private Gift requireByCode(String rawCode) {
        String code = normalizeCode(rawCode);
        Gift gift = gifts.findByShortCode(code)
                .orElseThrow(() -> new GiftException(
                        GiftException.Reason.NOT_FOUND, "No gift is bound to this tap."));
        assertCurrent(gift);
        return gift;
    }

    private Gift requireByUid(String rawUid) {
        String uid = UidNormalizer.normalize(rawUid);
        Gift gift = gifts.findByNfcUid(uid)
                .orElseThrow(() -> new GiftException(
                        GiftException.Reason.NOT_FOUND, "No gift is bound to this tap."));
        assertCurrent(gift);
        return gift;
    }

    private void assertCurrent(Gift gift) {
        if (gift.expiredAt(clock.instant())) {
            throw new GiftException(GiftException.Reason.EXPIRED, "This note has expired.");
        }
    }

    private String newCode() {
        for (int attempt = 0; attempt < 8; attempt++) {
            String code = codes.next(properties.codeLength());
            if (!gifts.existsByShortCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not allocate a short code.");
    }

    private NdefDescription ndefFor(String shortCode) {
        return NdefUriMessage.describe(properties.publicBaseUrl() + "/g/" + shortCode);
    }

    private CreatedGift toCreated(Gift gift, NdefDescription ndef) {
        return new CreatedGift(
                gift.getId(),
                gift.getShortCode(),
                gift.getNfcUid(),
                gift.getKind(),
                gift.getRecipientName(),
                gift.getSenderName(),
                gift.getTitle(),
                gift.passphraseRequired(),
                ndef.uri(),
                ndef);
    }

    public static String normalizeCode(String raw) {
        if (raw == null) {
            throw new GiftException(GiftException.Reason.NOT_FOUND, "No gift is bound to this tap.");
        }
        String code = raw.trim().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(code).matches()) {
            throw new GiftException(GiftException.Reason.NOT_FOUND, "No gift is bound to this tap.");
        }
        return code;
    }

    private static String required(String value, String label, int max) {
        String cleaned = optional(value, label, max);
        if (cleaned == null) {
            throw new GiftException(GiftException.Reason.VALIDATION, label + " is required.");
        }
        return cleaned;
    }

    private static String optional(String value, String label, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return limit(trimmed, label, max);
    }

    private static String limit(String value, String label, int max) {
        if (value.length() > max) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, label + " must be " + max + " characters or fewer.");
        }
        return value;
    }

    private record Prepared(
            String recipientName,
            String senderName,
            String title,
            String message,
            String audioUrl,
            String nfcUid,
            String passphraseHash,
            GiftKind kind,
            Instant expiresAt) {}
}
