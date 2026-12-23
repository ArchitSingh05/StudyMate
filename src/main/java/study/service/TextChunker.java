package study.service;

import org.springframework.stereotype.Component;
import study.model.Passage;
import java.util.*;

/** Keeps chunks on their original page so citations stay accurate. */
@Component
public class TextChunker {
    private static final int SIZE = 120;
    private static final int OVERLAP = 20;

    public List<Passage> split(int page, String text) {
        List<Passage> out = new ArrayList<>();
        for (String paragraph : text.split("\\R\\s*\\R")) {
            if (paragraph.isBlank()) continue;
            String[] words = paragraph.strip().split("\\s+");
            for (int i = 0; i < words.length; i += SIZE - OVERLAP) {
                int end = Math.min(i + SIZE, words.length);
                out.add(new Passage(page, String.join(" ", Arrays.copyOfRange(words, i, end))));
                if (end == words.length) break;
            }
        }
        return out;
    }
}
