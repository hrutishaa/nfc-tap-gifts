package dev.hrutishaa.nfctapgifts.web;

import dev.hrutishaa.nfctapgifts.config.AdminTokenGuard;
import dev.hrutishaa.nfctapgifts.gift.CreateGiftCommand;
import dev.hrutishaa.nfctapgifts.gift.CreatedGift;
import dev.hrutishaa.nfctapgifts.gift.GiftContent;
import dev.hrutishaa.nfctapgifts.gift.GiftException;
import dev.hrutishaa.nfctapgifts.gift.GiftKind;
import dev.hrutishaa.nfctapgifts.gift.GiftMetadata;
import dev.hrutishaa.nfctapgifts.gift.GiftService;
import dev.hrutishaa.nfctapgifts.gift.UidNormalizer;
import jakarta.servlet.http.HttpServletResponse;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PageController {

    private final GiftService gifts;
    private final AdminTokenGuard admin;

    public PageController(GiftService gifts, AdminTokenGuard admin) {
        this.gifts = gifts;
        this.admin = admin;
    }

    @GetMapping("/")
    public String home(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new CreateGiftForm());
        }
        model.addAttribute("adminRequired", admin.isRequired());
        return "home";
    }

    @PostMapping("/gifts")
    public String create(
            @ModelAttribute CreateGiftForm form, Model model, HttpServletResponse response) {
        try {
            admin.check(form.getAdminToken());
            CreatedGift created = gifts.create(toCommand(form));
            return "redirect:/gifts/" + created.shortCode() + "/program";
        } catch (GiftException exception) {
            if (exception.reason() == GiftException.Reason.UNAUTHORIZED) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            }
            form.clearSecrets();
            model.addAttribute("form", form);
            model.addAttribute("error", exception.getMessage());
            model.addAttribute("adminRequired", admin.isRequired());
            return "home";
        }
    }

    @GetMapping("/g/{shortCode}")
    public String showCode(@PathVariable String shortCode, Model model, HttpServletResponse response) {
        return show(shortCode, false, model, response);
    }

    @PostMapping("/g/{shortCode}")
    public String openCode(
            @PathVariable String shortCode,
            @RequestParam(value = "passphrase", required = false) String passphrase,
            Model model,
            HttpServletResponse response) {
        return open(shortCode, false, passphrase, model, response);
    }

    @GetMapping("/u/{uid}")
    public String showUid(@PathVariable String uid, Model model, HttpServletResponse response) {
        return show(uid, true, model, response);
    }

    @PostMapping("/u/{uid}")
    public String openUid(
            @PathVariable String uid,
            @RequestParam(value = "passphrase", required = false) String passphrase,
            Model model,
            HttpServletResponse response) {
        return open(uid, true, passphrase, model, response);
    }

    @GetMapping("/gifts/{shortCode}/program")
    public String program(@PathVariable String shortCode, Model model, HttpServletResponse response) {
        try {
            CreatedGift created = gifts.describe(shortCode);
            model.addAttribute("gift", created);
            model.addAttribute("adminRequired", admin.isRequired());
            model.addAttribute("kindClass", LetterView.kindClass(created.kind()));
            return "program";
        } catch (GiftException exception) {
            return missing(exception, model, response);
        }
    }

    @PostMapping("/gifts/{shortCode}/nfc-uid")
    public String bindFromPage(
            @PathVariable String shortCode,
            @RequestParam(value = "nfcUid", required = false) String nfcUid,
            @RequestParam(value = "adminToken", required = false) String adminToken,
            Model model,
            HttpServletResponse response,
            RedirectAttributes redirectAttributes) {
        final String code;
        try {
            code = GiftService.normalizeCode(shortCode);
        } catch (GiftException exception) {
            return missing(exception, model, response);
        }
        try {
            admin.check(adminToken);
            gifts.bindUid(code, nfcUid);
            redirectAttributes.addFlashAttribute("notice", "UID bound to this gift.");
        } catch (GiftException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return "redirect:/gifts/" + code + "/program";
    }

    private String show(String key, boolean uid, Model model, HttpServletResponse response) {
        try {
            GiftMetadata metadata = uid ? gifts.metadataByUid(key) : gifts.metadataByCode(key);
            model.addAttribute("letter", LetterView.sealed(metadata, action(key, uid, metadata.shortCode())));
            return "gift";
        } catch (GiftException exception) {
            return missing(exception, model, response);
        }
    }

    private String open(
            String key, boolean uid, String passphrase, Model model, HttpServletResponse response) {
        try {
            GiftContent content = uid ? gifts.openByUid(key, passphrase) : gifts.openByCode(key, passphrase);
            model.addAttribute("letter", LetterView.opened(content, action(key, uid, content.shortCode())));
            return "gift";
        } catch (GiftException exception) {
            if (exception.reason() == GiftException.Reason.BAD_PASSPHRASE) {
                GiftMetadata metadata = uid ? gifts.metadataByUid(key) : gifts.metadataByCode(key);
                model.addAttribute("letter", LetterView.sealed(metadata, action(key, uid, metadata.shortCode())));
                model.addAttribute("error", exception.getMessage());
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return "gift";
            }
            return missing(exception, model, response);
        }
    }

    private static String action(String key, boolean uid, String shortCode) {
        if (uid) {
            return "/u/" + UidNormalizer.normalize(key);
        }
        return "/g/" + shortCode;
    }

    private String missing(GiftException exception, Model model, HttpServletResponse response) {
        boolean expired = exception.reason() == GiftException.Reason.EXPIRED;
        response.setStatus(expired ? HttpServletResponse.SC_GONE : HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("title", expired ? "This note has been put away" : "No note at this tap");
        model.addAttribute("detail", exception.getMessage());
        return "missing";
    }

    private static CreateGiftCommand toCommand(CreateGiftForm form) {
        GiftKind kind;
        try {
            kind = GiftKind.valueOf(form.getKind() == null ? "" : form.getKind().trim());
        } catch (IllegalArgumentException ex) {
            throw new GiftException(GiftException.Reason.VALIDATION, "Choose a letter, a voice, or a wish.");
        }
        return new CreateGiftCommand(
                form.getRecipientName(),
                form.getSenderName(),
                form.getTitle(),
                form.getMessage(),
                form.getAudioUrl(),
                form.getNfcUid(),
                form.getPassphrase(),
                kind,
                parseExpiry(form.getExpiresAt()));
    }

    private static Instant parseExpiry(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC);
        } catch (DateTimeException ex) {
            throw new GiftException(
                    GiftException.Reason.VALIDATION, "Expiry must be a UTC time like 2026-12-31T18:00.");
        }
    }
}
