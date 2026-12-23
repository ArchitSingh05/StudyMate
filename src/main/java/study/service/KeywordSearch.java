package study.service;

import org.springframework.stereotype.Service;
import study.model.Passage;
import java.util.*;

/** BM25 ranks passages by term rarity, frequency and passage length. */
@Service
public class KeywordSearch {
    private static final Set<String> STOP = Set.of("", "what","is","are","the","of","a","an",
        "and","in","to","explain","how","does","why","can","you","me","about","for","do");
    private static final double K1 = 1.2;
    private static final double B = 0.75;

    private List<String> terms(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
            .filter(word -> !STOP.contains(word)).toList();
    }

    public List<Passage> search(List<Passage> passages, String question) {
        Set<String> query = new HashSet<>(terms(question));
        if (query.isEmpty() || passages.isEmpty()) return List.of();

        var tokens = passages.stream().map(p -> terms(p.text())).toList();
        double average = tokens.stream().mapToInt(List::size).average().orElse(0);
        if (average == 0) return List.of();

        // A term that occurs in very few passages helps narrow down the answer.
        Map<String, Double> weights = new HashMap<>();
        for (String word : query) {
            long count = tokens.stream().filter(words -> words.contains(word)).count();
            weights.put(word, Math.log(1 + (tokens.size() - count + 0.5) / (count + 0.5)));
        }

        record Hit(Passage source, double score) {}
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < passages.size(); i++) {
            var words = tokens.get(i);
            double penalty = K1 * (1 - B + B * words.size() / average);
            double score = 0;
            for (String word : query) {
                int frequency = Collections.frequency(words, word);
                score += weights.get(word) * frequency * (K1 + 1) / (frequency + penalty);
            }
            if (score > 0) hits.add(new Hit(passages.get(i), score));
        }
        return hits.stream().sorted(Comparator.comparingDouble(Hit::score).reversed())
            .limit(3).map(Hit::source).toList();
    }
}
