package study.controller;

import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import study.repository.HistoryRepository;

@RestController
@RequestMapping("/api/history")
public class HistoryController {
    private final HistoryRepository history;

    public HistoryController(HistoryRepository history) {
        this.history = history;
    }

    @GetMapping
    public List<Map<String,Object>> recent(Principal user) {
        return history.recent(user.getName());
    }

    @DeleteMapping
    @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void clear(Principal user) {
        history.clear(user.getName());
    }
}
