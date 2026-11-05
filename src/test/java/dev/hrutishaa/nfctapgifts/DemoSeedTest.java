package dev.hrutishaa.nfctapgifts;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "app.seed-sample=true",
    "spring.datasource.url=jdbc:h2:mem:nfctapgifts-demo;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE"
})
@AutoConfigureMockMvc
class DemoSeedTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sampleGiftOpensWithTheDocumentedPassphrase() throws Exception {
        mockMvc.perform(get("/g/KEEPSAKE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Asha")))
                .andExpect(content().string(not(containsString("corner slice"))));

        mockMvc.perform(post("/g/KEEPSAKE").param("passphrase", "open-me"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("corner slice")));

        mockMvc.perform(get("/gifts/KEEPSAKE/program"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/g/KEEPSAKE")))
                .andExpect(content().string(not(containsString("corner slice"))));
    }
}
