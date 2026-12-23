package study;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import study.ai.GeminiClient;
import study.service.SemanticSearch;
import study.model.Passage;
import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AccountTest {
    @Autowired MockMvc browser;
    @Autowired ObjectMapper json;
    @Autowired SemanticSearch semantic;
    @MockitoBean GeminiClient gemini;

    private String token(String action, String name) throws Exception {
        String result = browser.perform(post("/api/auth/" + action).contentType("application/json")
            .content(json.writeValueAsString(new study.dto.Credentials(name, "example-only-123"))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(result).get("token").asText();
    }

    @Test void semanticParaphrase() {
        var match = new Passage(1, "A physician treats sick patients.");
        var other = new Passage(2, "Volcanoes release lava.");
        var hits = semantic.rank(List.of(other, match), "Doctors care for ill people", List.of());
        assertEquals(match, hits.getFirst());
    }

    @Test void bearerAccessAndIsolation() throws Exception {
        browser.perform(get("/api/documents")).andExpect(status().isUnauthorized());
        token("register","alice");
        String a = token("login","alice");
        String b = token("register","bob");
        var file = new MockMultipartFile("file","biology.txt","text/plain",
            "Mitochondria produce energy inside cells.".getBytes());
        var saved = browser.perform(multipart("/api/documents").file(file).header("Authorization",a))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(saved).get("id").asLong();
        String input = json.writeValueAsString(new study.dto.Question(List.of(id), "Mitochondria"));
        browser.perform(get("/api/documents").header("Authorization",b)).andExpect(jsonPath("$.length()").value(0));
        browser.perform(delete("/api/documents/"+id).header("Authorization",b)).andExpect(status().isNotFound());
        browser.perform(post("/api/ask").header("Authorization",b).contentType("application/json").content(input))
            .andExpect(jsonPath("$.sources").isEmpty());
        when(gemini.generate(anyString())).thenReturn("Energy [1]");
        browser.perform(post("/api/ask").header("Authorization",a).contentType("application/json").content(input))
            .andExpect(jsonPath("$.answer").value("Energy [1]"));
        browser.perform(get("/api/history").header("Authorization",a)).andExpect(jsonPath("$[0].answer.sources[0].document").value("biology.txt"));
        browser.perform(get("/api/history").header("Authorization",b)).andExpect(jsonPath("$.length()").value(0));
        browser.perform(post("/api/decks/quiz").header("Authorization",a).contentType("application/json").content(input))
            .andExpect(jsonPath("$.cards[0].choices").isNotEmpty());
        when(gemini.configured()).thenReturn(true);
        when(gemini.generate(anyString())).thenReturn("""
            [{"front":"What produces energy?","answer":"Mitochondria","source":1,"choices":[]}]
            """);
        browser.perform(post("/api/decks/cards").header("Authorization",a).contentType("application/json").content(input))
            .andExpect(jsonPath("$.generated").value(true));
        browser.perform(delete("/api/history").header("Authorization",a)).andExpect(status().isNoContent());
        browser.perform(delete("/api/documents/"+id).header("Authorization",a)).andExpect(status().isNoContent());
    }
}
