package study.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import study.ai.GeminiClient;
import study.ai.PromptBuilder;
import study.dto.AnswerResponse;
import study.model.Passage;
import java.io.IOException;
import java.util.List;

/** Start here to follow the entire retrieval and generation process. */
@Service
public class StudyService {
    private final DocumentReader reader;
    private final KeywordSearch search;
    private final PromptBuilder prompts;
    private final GeminiClient gemini;

    private final SemanticSearch semantic;
    public StudyService(DocumentReader reader, KeywordSearch search,
                        PromptBuilder prompts, GeminiClient gemini, SemanticSearch semantic) {
        this.semantic = semantic;
        this.reader = reader;
        this.search = search;
        this.prompts = prompts;
        this.gemini = gemini;
    }

    public List<Passage> retrieve(List<Passage> passages, String question) {
        return semantic.rank(passages, question, search.search(passages, question));
    }

    public AnswerResponse answer(MultipartFile file, String question)
            throws IOException, InterruptedException {
        List<Passage> passages = reader.read(file);
        return answer(passages, question);
    }

    public AnswerResponse answer(List<Passage> passages, String question) throws InterruptedException {
        List<Passage> sources = retrieve(passages, question);

        // Avoid calling Gemini when there is no evidence to send.
        if (sources.isEmpty()) {
            return new AnswerResponse("No matching passages. Try words from the notes.", sources);
        }

        String prompt = prompts.build(question, sources);
        String answer = gemini.generate(prompt);
        return new AnswerResponse(answer, sources);
    }
}
