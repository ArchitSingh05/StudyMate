package study.service;

import dev.langchain4j.model.embedding.onnx.allminilml6v2q.AllMiniLmL6V2QuantizedEmbeddingModel;
import org.springframework.stereotype.Service;
import study.model.Passage;
import java.nio.ByteBuffer;
import java.util.*;

@Service
public class SemanticSearch {
    private final AllMiniLmL6V2QuantizedEmbeddingModel model = new AllMiniLmL6V2QuantizedEmbeddingModel();

    public float[] embed(String text) {
        return model.embed(text).content().vector();
    }

    public byte[] encode(String text) {
        float[] vector = embed(text);
        var buffer = ByteBuffer.allocate(vector.length * Float.BYTES);
        buffer.asFloatBuffer().put(vector);
        return buffer.array();
    }

    public float[] decode(byte[] bytes) {
        float[] vector = new float[bytes.length / Float.BYTES];
        ByteBuffer.wrap(bytes).asFloatBuffer().get(vector);
        return vector;
    }

    private double cosine(float[] a, float[] b) {
        double dot = 0, left = 0, right = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            left += a[i] * a[i];
            right += b[i] * b[i];
        }
        return dot / Math.max(1e-12, Math.sqrt(left * right));
    }

    // A lexical match adds a rank bonus. Semantic matches can qualify without shared words.
    public List<Passage> rank(List<Passage> passages, String question, List<Passage> lexical) {
        if (passages.isEmpty()) return List.of();
        float[] query = embed(question);
        record Match(Passage passage, double score) {}
        List<Match> matches = new ArrayList<>();
        for (Passage passage : passages) {
            float[] vector = passage.vector() == null ? embed(passage.text()) : passage.vector();
            double score = cosine(query, vector);
            int rank = lexical.indexOf(passage);
            if (rank >= 0 || score >= 0.38)
                matches.add(new Match(passage, score + (rank < 0 ? 0 : 0.35 / (rank + 1))));
        }
        return matches.stream().sorted(Comparator.comparingDouble(Match::score).reversed())
            .limit(3).map(Match::passage).toList();
    }
}
