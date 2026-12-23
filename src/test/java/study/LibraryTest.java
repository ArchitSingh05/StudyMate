package study;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study.ai.GeminiClient;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.security.test.context.support.WithMockUser
@SpringBootTest
@AutoConfigureMockMvc
class LibraryTest {
    @Autowired MockMvc browser;
    @MockitoBean GeminiClient gemini;

    private long upload(String name, String content) throws Exception {
        var file = new MockMultipartFile("file", name, "text/plain", content.getBytes());
        String result = browser.perform(multipart("/api/documents").file(file))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        browser.perform(multipart("/api/documents").file(file)).andExpect(status().isConflict());
        return new ObjectMapper().readTree(result).get("id").asLong();
    }

    @Test void storesSelectsRanksAndRemoves() throws Exception {
        long os = upload("os.txt", "Deadlock blocks progress.");
        long db = upload("db.txt", "Transactions provide isolation.");
        browser.perform(get("/api/documents")).andExpect(jsonPath("$.length()").value(2));
        browser.perform(post("/api/ask").contentType("application/json")
            .content("{\"ids\":[" + db + "],\"question\":\"Deadlock?\"}"))
            .andExpect(jsonPath("$.sources").isEmpty());
        verifyNoInteractions(gemini);
        when(gemini.generate(anyString())).thenReturn("Example [1] [2]");
        browser.perform(post("/api/ask").contentType("application/json")
            .content("{\"ids\":[" + os + "," + db + "],\"question\":\"deadlock blocks isolation\"}"))
            .andExpect(jsonPath("$.sources[0].document").value("os.txt"))
            .andExpect(jsonPath("$.sources[1].document").value("db.txt"));
        browser.perform(delete("/api/documents/" + os)).andExpect(status().isNoContent());
        browser.perform(delete("/api/documents/" + db)).andExpect(status().isNoContent());
        browser.perform(get("/api/documents")).andExpect(jsonPath("$.length()").value(0));
    }
}
