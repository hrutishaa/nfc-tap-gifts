package dev.hrutishaa.nfctapgifts;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import dev.hrutishaa.nfctapgifts.gift.Gift;
import dev.hrutishaa.nfctapgifts.gift.GiftKind;
import dev.hrutishaa.nfctapgifts.gift.GiftRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class GiftFlowTest {

    private static final String SECRET = "the hidden sentence about blue kites";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GiftRepository gifts;

    @Test
    void homeAndHealthAreUp() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("A tap, then a note only they can open.")));
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/api"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.create").value("POST /api/gifts"));
    }

    @Test
    void createKeepsTheNoteOffTheTagAndOutOfTheGet() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientName": "Asha",
                                  "senderName": "R.",
                                  "title": "Corner slice",
                                  "message": "%s",
                                  "kind": "NOTE",
                                  "passphrase": "our-table"
                                }
                                """.formatted(SECRET)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/g/")))
                .andExpect(jsonPath("$.passphraseRequired").value(true))
                .andExpect(jsonPath("$.ndef.fitsNtag213").value(true))
                .andExpect(jsonPath("$.ndef.messageHex").value(startsWith("D1011A5503")))
                .andExpect(jsonPath("$.ndef.tlvHex").value(startsWith("031E")))
                .andExpect(jsonPath("$.tapUrl").value(startsWith("http://localhost:8080/g/")))
                .andExpect(content().string(not(containsString(SECRET))))
                .andExpect(content().string(not(containsString("our-table"))))
                .andReturn();

        String code = JsonPath.read(created.getResponse().getContentAsString(), "$.shortCode");
        Gift stored = gifts.findByShortCode(code).orElseThrow();
        assertNotEquals("our-table", stored.getPassphraseHash());
        assertTrue(stored.getPassphraseHash().startsWith("$2"));

        mockMvc.perform(get("/api/gifts/" + code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passphraseRequired").value(true))
                .andExpect(jsonPath("$.revealCount").value(0))
                .andExpect(content().string(not(containsString(SECRET))))
                .andExpect(content().string(not(containsString("Corner slice"))));

        mockMvc.perform(get("/g/" + code))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("X-Robots-Tag", "noindex, nofollow"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")))
                .andExpect(content().string(containsString("Unseal")))
                .andExpect(content().string(not(containsString(SECRET))));

        mockMvc.perform(post("/api/gifts/" + code + "/open")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"passphrase\":\"nope\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(not(containsString(SECRET))));

        mockMvc.perform(post("/g/" + code).param("passphrase", "nope"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(not(containsString(SECRET))));

        mockMvc.perform(post("/api/gifts/" + code + "/open")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"passphrase\":\"our-table\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(SECRET))
                .andExpect(jsonPath("$.revealCount").value(1));

        mockMvc.perform(get("/api/gifts/" + code))
                .andExpect(jsonPath("$.revealCount").value(1));
    }

    @Test
    void pageEscapesTheMessageAndVoiceNeedsAudio() throws Exception {
        String code = create("""
                {
                  "recipientName": "Asha",
                  "senderName": "R.",
                  "message": "<script>alert(1)</script>",
                  "kind": "NOTE"
                }
                """);
        mockMvc.perform(post("/g/" + code))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert"))));

        mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recipientName":"Asha","senderName":"R.","kind":"VOICE"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A voice gift needs an http(s) audio URL."));

        mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientName": "Asha",
                                  "senderName": "R.",
                                  "kind": "VOICE",
                                  "audioUrl": "javascript:alert(1)"
                                }
                                """))
                .andExpect(status().isBadRequest());

        String voice = create("""
                {
                  "recipientName": "Asha",
                  "senderName": "R.",
                  "kind": "VOICE",
                  "message": "Play this on the walk home.",
                  "audioUrl": "https://example.com/voice.mp3"
                }
                """);
        mockMvc.perform(post("/g/" + voice))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://example.com/voice.mp3")))
                .andExpect(content().string(containsString("Play this on the walk home.")));
    }

    @Test
    void uidBindingIsUniqueAndOpensTheSameGift() throws Exception {
        String code = create("""
                {
                  "recipientName": "Asha",
                  "senderName": "R.",
                  "message": "Bound to the keys.",
                  "kind": "NOTE",
                  "nfcUid": "04:A1:B2:C3:D4:E5:F6"
                }
                """);
        mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "recipientName": "Asha",
                                  "senderName": "R.",
                                  "message": "Second copy.",
                                  "kind": "NOTE",
                                  "nfcUid": "04A1B2C3D4E5F6"
                                }
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/u/04a1b2c3d4e5f6"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Bound to the keys."))));
        mockMvc.perform(post("/u/04A1B2C3D4E5F6"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bound to the keys.")));

        mockMvc.perform(patch("/api/gifts/" + code + "/nfc-uid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nfcUid\":\"04:AA:BB:CC:DD:EE:11\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nfcUid").value("04AABBCCDDEE11"));
    }

    @Test
    void expiredGiftIsGoneAndDoesNotLeakTheBody() throws Exception {
        gifts.save(Gift.create(
                UUID.randomUUID(),
                "LAPSED22",
                null,
                GiftKind.NOTE,
                "Asha",
                "R.",
                "Old",
                "the expired sentence about blue kites",
                null,
                null,
                Instant.now().minusSeconds(120),
                Instant.now().minusSeconds(30)));

        mockMvc.perform(post("/api/gifts/LAPSED22/open"))
                .andExpect(status().isGone())
                .andExpect(content().string(not(containsString("the expired sentence about blue kites"))));
        mockMvc.perform(get("/g/LAPSED22"))
                .andExpect(status().isGone())
                .andExpect(content().string(containsString("This note has been put away")));
    }

    @Test
    void unknownTapAndBlankLetterAreRejected() throws Exception {
        mockMvc.perform(get("/g/NOTACODE"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"recipientName":"Asha","senderName":"R.","kind":"NOTE","message":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Write the letter or the wish."));
        mockMvc.perform(post("/gifts")
                        .param("recipientName", "Asha")
                        .param("senderName", "R.")
                        .param("kind", "WISH")
                        .param("message", "Stay until the song ends."))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", containsString("/program")));
    }

    @Test
    void programPageShowsBytesWithoutTheMessage() throws Exception {
        String code = create("""
                {
                  "recipientName": "Asha",
                  "senderName": "R.",
                  "message": "Do not print this on the chip.",
                  "kind": "WISH"
                }
                """);
        mockMvc.perform(get("/gifts/" + code + "/program"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("NDEF URI record")))
                .andExpect(content().string(containsString("D101")))
                .andExpect(content().string(not(containsString("Do not print this on the chip."))));
        assertFalse(gifts.findByShortCode(code).orElseThrow().getMessage().isBlank());
    }

    private String create(String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.shortCode");
    }
}
