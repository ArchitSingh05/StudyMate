package study.controller;

import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import study.dto.Question;
import study.repository.LibraryRepository;
import study.service.*;

@RestController
public class DeckController {
    private final LibraryRepository library;
    private final StudyService study;
    private final DeckService decks;

    public DeckController(LibraryRepository library, StudyService study, DeckService decks) {
        this.library = library;
        this.study = study;
        this.decks = decks;
    }

    @PostMapping("/api/decks/{mode}")
    public Map<String,Object> build(@PathVariable String mode, @RequestBody Question input)
            throws InterruptedException {
        if (!Set.of("quiz", "cards").contains(mode) || input.ids() == null || input.ids().isEmpty()
                || input.ids().size() > 100 || input.question() == null || input.question().length() > 500)
            throw new ResponseStatusException(BAD_REQUEST, "Choose notes and a valid study mode.");
        var passages = library.read(input.ids());
        var sources = input.question().isBlank() ? passages.stream().limit(3).toList()
            : study.retrieve(passages, input.question());
        if (sources.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "Try a different topic.");
        boolean quiz = mode.equals("quiz");
        var cards = decks.generate(sources, quiz);
        boolean generated = !cards.isEmpty();
        if (!generated) cards = decks.practice(sources, quiz);
        if (cards.isEmpty()) throw new ResponseStatusException(BAD_REQUEST, "Choose longer notes.");
        return Map.of("cards", cards, "sources", sources, "generated", generated);
    }
}
