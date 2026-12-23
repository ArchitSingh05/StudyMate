package study.ai;

import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.Map;
import java.net.URI;
import java.net.http.*;
import java.io.IOException;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Handles the network request and translates Gemini's response to plain text. */
@Component
public class GeminiClient {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();

    String key = System.getenv().getOrDefault("GEMINI_API_KEY", "").strip();
    URI endpoint = URI.create("https://generativelanguage.googleapis.com/v1beta/interactions");

    public boolean configured() { return !key.isBlank(); }

    public String generate(String prompt) throws InterruptedException {
        if (key.isBlank()) return "Search only. Set GEMINI_API_KEY and restart StudyMate for AI answers.";
        try {
            var body = Map.of("model", System.getenv().getOrDefault("GEMINI_MODEL","gemini-helium"),
                "input", prompt, "store", false);
            var request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(90)).header("Content-Type","application/json")
                .header("x-goog-api-key", key).header("Api-Revision", "2026-05-20")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2)
                return "Search only. Gemini returned HTTP " + response.statusCode() + ". Check the API key, model and quota.";
            var data = json.readTree(response.body());
            String answer = data.path("output_text").asText("").strip();
            if (answer.isEmpty()) {
                for (var step : data.path("steps")) {
                    if ("model_output".equals(step.path("type").asText()))
                        for (var part : step.path("content"))
                            if ("text".equals(part.path("type").asText())) answer += part.path("text").asText("");
                }
            }
            if (!answer.isBlank()) return answer;
        } catch (IOException unavailable) {
            // The retrieved passages remain useful offline.
        }
        return "Search only. Gemini did not return an answer.";
    }
}



