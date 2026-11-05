package dev.hrutishaa.nfctapgifts.web;

import dev.hrutishaa.nfctapgifts.config.AdminTokenGuard;
import dev.hrutishaa.nfctapgifts.gift.CreateGiftCommand;
import dev.hrutishaa.nfctapgifts.gift.CreatedGift;
import dev.hrutishaa.nfctapgifts.gift.GiftContent;
import dev.hrutishaa.nfctapgifts.gift.GiftMetadata;
import dev.hrutishaa.nfctapgifts.gift.GiftService;
import dev.hrutishaa.nfctapgifts.gift.NfcBinding;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class GiftApiController {

    private final GiftService gifts;
    private final AdminTokenGuard admin;

    public GiftApiController(GiftService gifts, AdminTokenGuard admin) {
        this.gifts = gifts;
        this.admin = admin;
    }

    @GetMapping
    public Map<String, String> index() {
        return Map.of(
                "name", "nfc-tap-gifts",
                "create", "POST /api/gifts",
                "metadata", "GET /api/gifts/{shortCode}",
                "open", "POST /api/gifts/{shortCode}/open",
                "bindUid", "PATCH /api/gifts/{shortCode}/nfc-uid",
                "metadataByUid", "GET /api/gifts/by-uid/{uid}",
                "openByUid", "POST /api/gifts/by-uid/{uid}/open",
                "page", "GET /g/{shortCode}");
    }

    @PostMapping("/gifts")
    public ResponseEntity<CreatedGift> create(
            @Valid @RequestBody CreateGiftRequest request,
            @RequestHeader(value = "X-Admin-Token", required = false) String adminToken) {
        admin.check(adminToken);
        CreatedGift created = gifts.create(toCommand(request));
        return ResponseEntity.created(URI.create(created.tapUrl())).body(created);
    }

    @GetMapping("/gifts/{shortCode}")
    public GiftMetadata metadata(@PathVariable String shortCode) {
        return gifts.metadataByCode(shortCode);
    }

    @PostMapping("/gifts/{shortCode}/open")
    public GiftContent open(
            @PathVariable String shortCode, @Valid @RequestBody(required = false) OpenGiftRequest request) {
        return gifts.openByCode(shortCode, request == null ? null : request.passphrase());
    }

    @PatchMapping("/gifts/{shortCode}/nfc-uid")
    public NfcBinding bind(
            @PathVariable String shortCode,
            @Valid @RequestBody BindNfcRequest request,
            @RequestHeader(value = "X-Admin-Token", required = false) String adminToken) {
        admin.check(adminToken);
        return gifts.bindUid(shortCode, request.nfcUid());
    }

    @GetMapping("/gifts/by-uid/{uid}")
    public GiftMetadata metadataByUid(@PathVariable String uid) {
        return gifts.metadataByUid(uid);
    }

    @PostMapping("/gifts/by-uid/{uid}/open")
    public GiftContent openByUid(
            @PathVariable String uid, @Valid @RequestBody(required = false) OpenGiftRequest request) {
        return gifts.openByUid(uid, request == null ? null : request.passphrase());
    }

    private static CreateGiftCommand toCommand(CreateGiftRequest request) {
        return new CreateGiftCommand(
                request.recipientName(),
                request.senderName(),
                request.title(),
                request.message(),
                request.audioUrl(),
                request.nfcUid(),
                request.passphrase(),
                request.kind(),
                request.expiresAt());
    }
}
