package study.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import study.dto.AnswerResponse;
import study.service.StudyService;
import java.io.IOException;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

/** Receives the form fields and translates invalid input to HTTP 400. */
@RestController
public class QuestionController {
    private final StudyService service;

    public QuestionController(StudyService service) {
        this.service = service;
    }

    @PostMapping("/ask")
    public AnswerResponse ask(@RequestParam MultipartFile file, @RequestParam String question)
            throws InterruptedException {
        if (question.isBlank()) throw new ResponseStatusException(BAD_REQUEST, "Enter a question.");
        try {
            return service.answer(file, question);
        } catch (IOException e) {
            throw new ResponseStatusException(BAD_REQUEST, "Could not read this file. Check for PDF encryption.");
        }
    }
}
