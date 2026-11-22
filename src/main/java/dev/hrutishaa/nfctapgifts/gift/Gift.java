package dev.hrutishaa.nfctapgifts.gift;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "gifts")
public class Gift {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Column(name = "short_code", nullable = false, unique = true, length = 16)
    private String shortCode;

    @Column(name = "nfc_uid", unique = true, length = 20)
    private String nfcUid;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private GiftKind kind;

    @Column(name = "recipient_name", nullable = false, length = 80)
    private String recipientName;

    @Column(name = "sender_name", nullable = false, length = 80)
    private String senderName;

    @Column(length = 120)
    private String title;

    @Column(length = 4000)
    private String message;

    @Column(name = "audio_url", length = 500)
    private String audioUrl;

    @Column(name = "passphrase_hash", length = 80)
    private String passphraseHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "reveal_count", nullable = false)
    private long revealCount;

    protected Gift() {}

    public static Gift create(
            UUID id,
            String shortCode,
            String nfcUid,
            GiftKind kind,
            String recipientName,
            String senderName,
            String title,
            String message,
            String audioUrl,
            String passphraseHash,
            Instant createdAt,
            Instant expiresAt) {
        Gift gift = new Gift();
        gift.id = id;
        gift.shortCode = shortCode;
        gift.nfcUid = nfcUid;
        gift.kind = kind;
        gift.recipientName = recipientName;
        gift.senderName = senderName;
        gift.title = title;
        gift.message = message;
        gift.audioUrl = audioUrl;
        gift.passphraseHash = passphraseHash;
        gift.createdAt = createdAt;
        gift.expiresAt = expiresAt;
        gift.revealCount = 0;
        return gift;
    }

    public void bindUid(String uid) {
        this.nfcUid = uid;
    }

    public void recordReveal() {
        this.revealCount++;
    }

    public boolean passphraseRequired() {
        return passphraseHash != null;
    }

    public boolean expiredAt(Instant now) {
        return expiresAt != null && !expiresAt.isAfter(now);
    }

    public UUID getId() {
        return id;
    }

    public String getShortCode() {
        return shortCode;
    }

    public String getNfcUid() {
        return nfcUid;
    }

    public GiftKind getKind() {
        return kind;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public String getPassphraseHash() {
        return passphraseHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public long getRevealCount() {
        return revealCount;
    }

    @Override
    public String toString() {
        return "Gift{" + id + "," + shortCode + "}";
    }
}
