package study.service;
import study.model.Passage;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

class RetrievalTest {
    private final KeywordSearch search = new KeywordSearch();
    @Test void retrievesAndAbstains() throws Exception {
        var file = new MockMultipartFile("file","notes.txt","text/plain",
            "A process runs.\n\nDeadlock blocks progress.".getBytes());
        var notes = new DocumentReader(new TextChunker()).read(file);
        assertEquals(2, notes.size());
        assertEquals(List.of(notes.get(1)), search.search(notes,"What is a deadlock?"));
        assertTrue(search.search(notes,"What is photosynthesis?").isEmpty());
    }
    @Test void preservesPageAndOverlap() {
        var notes = new TextChunker().split(5, "word ".repeat(119)+"boundary last");
        assertEquals(2, notes.size());
        assertEquals(5, notes.get(1).page());
        assertEquals(2, search.search(notes,"boundary").size());
    }
}
