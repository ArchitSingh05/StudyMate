package study.ai;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GeminiClientTest {
    @Test void geminiAndFallback() throws Exception {
        var app = new GeminiClient();
        String prompt = "[1] Deadlock blocks progress.\nQuestion: Deadlock?";
        app.key = "";
        assertTrue(app.generate(prompt).contains("Search only"));
        var server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/", exchange -> {
            var body = new String(exchange.getRequestBody().readAllBytes());
            boolean valid = "fake".equals(exchange.getRequestHeaders().getFirst("x-goog-api-key"))
                && body.contains("[1] Deadlock blocks progress.") && body.contains("Question: Deadlock?");
            byte[] reply = """
                {"output_text":"Progress stops [1]."}
                """.getBytes();
            exchange.sendResponseHeaders(valid ? 200 : 403, reply.length);
            exchange.getResponseBody().write(reply);
            exchange.close();
        });
        server.start();
        try {
            app.endpoint = java.net.URI.create("http://127.0.0.1:"+server.getAddress().getPort()+"/");
            app.key = "fake";
            assertEquals("Progress stops [1].",app.generate(prompt));
            app.key = "invalid";
            assertTrue(app.generate(prompt).contains("403"));
        } finally { server.stop(0); }
    }
}


