package dev.hrutishaa.nfctapgifts;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "app.admin-token=test-token",
    "spring.datasource.url=jdbc:h2:mem:nfctapgifts-admin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
class AdminTokenTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createRequiresTheHeaderAndTheFormField() throws Exception {
        String body = """
                {
                  "recipientName": "Asha",
                  "senderName": "R.",
                  "message": "Tokened.",
                  "kind": "NOTE"
                }
                """;
        mockMvc.perform(post("/api/gifts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/gifts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Admin-Token", "test-token")
                        .content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/gifts")
                        .param("recipientName", "Asha")
                        .param("senderName", "R.")
                        .param("kind", "NOTE")
                        .param("message", "From the form."))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("admin token")));
    }
}
