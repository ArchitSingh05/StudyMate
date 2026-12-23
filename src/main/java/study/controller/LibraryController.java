package study.controller;

import java.io.IOException;
import java.util.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.*;
import study.ai.GeminiClient;
import study.dto.*;
import study.repository.LibraryRepository;
import study.service.*;

@RestController
@RequestMapping("/api")
public class LibraryController {
    private final LibraryRepository library;
    private final DocumentReader reader;
    private final StudyService study;
    private final GeminiClient gemini;

    private final study.repository.HistoryRepository history;

    public LibraryController(LibraryRepository library, DocumentReader reader,
                             StudyService study, GeminiClient gemini, study.repository.HistoryRepository history) {
        this.history = history;
        this.library = library;
        this.reader = reader;
        this.study = study;
        this.gemini = gemini;
    }

    @GetMapping("/documents")
    public List<DocumentSummary> documents() {
        return library.list();
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("configured", gemini.configured());
    }

    @PostMapping("/documents")
    @ResponseStatus(CREATED)
    public DocumentSummary upload(@RequestParam MultipartFile file) {
        String name = Objects.toString(file.getOriginalFilename(), "").replace('\\','/');
        name = name.substring(name.lastIndexOf('/') + 1);
        if (name.length() > 255) throw new ResponseStatusException(BAD_REQUEST, "Shorten the filename.");
        try {
            var passages = reader.read(file);
            String digest = HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(file.getBytes()));
            return library.save(name, digest, passages);
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(CONFLICT, "These notes are already saved.");
        } catch (IOException e) {
            throw new ResponseStatusException(BAD_REQUEST, "Cannot read the file. Check for PDF encryption.");
        }
    }

    @DeleteMapping("/documents/{id}")
    @ResponseStatus(NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (!library.delete(id)) throw new ResponseStatusException(NOT_FOUND, "Notes already removed.");
    }

    @PostMapping("/ask")
    public AnswerResponse ask(@RequestBody Question question, java.security.Principal user) throws InterruptedException {
        if (question.question() == null || question.question().isBlank() || question.question().length() > 500)
            throw new ResponseStatusException(BAD_REQUEST, "Enter a question of up to 500 characters.");
        if (question.ids() == null || question.ids().isEmpty() || question.ids().size() > 100)
            throw new ResponseStatusException(BAD_REQUEST, "Choose 1 to 100 documents.");
        var result = study.answer(library.read(question.ids()), question.question());
        if (!result.sources().isEmpty()) history.save(user.getName(), question.question(), result);
        return result;
    }
}
