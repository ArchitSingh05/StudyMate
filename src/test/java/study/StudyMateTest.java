package study;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import study.ai.GeminiClient;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.security.test.context.support.WithMockUser
@SpringBootTest
@AutoConfigureMockMvc
class StudyMateTest {
    @Autowired MockMvc browser;
    @MockitoBean GeminiClient gemini;

    @Test void formReturnsAnswerAndSource() throws Exception {
        when(gemini.generate(contains("[1] Deadlock blocks progress."))).thenReturn("Progress stops [1].");
        browser.perform(multipart("/ask").file("file", "Deadlock blocks progress.".getBytes())
                .param("question", "Deadlock?"))
                .andExpect(status().isBadRequest());
        browser.perform(multipart("/ask").file(new org.springframework.mock.web.MockMultipartFile(
                "file", "notes.txt", "text/plain", "Deadlock blocks progress.".getBytes()))
                .param("question", "Deadlock?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Progress stops [1]."))
                .andExpect(jsonPath("$.sources[0].page").value(1));
    }
}
