package study.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import study.dto.AnswerResponse;
import java.util.*;

@Repository
public class HistoryRepository {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public HistoryRepository(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    public void save(String user, String question, AnswerResponse answer) {
        try {
            db.update("INSERT INTO history(username,question,response) VALUES (?,?,?)",
                user, question, json.writeValueAsString(answer));
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot save history", e);
        }
    }

    public List<Map<String,Object>> recent(String user) {
        return db.query("""
            SELECT question, response, created_at FROM history WHERE username=?
            ORDER BY id DESC LIMIT 30
            """, (row, i) -> {
                try {
                    return Map.of("question", row.getString(1), "answer", json.readTree(row.getString(2)),
                        "created", row.getTimestamp(3).toInstant());
                } catch (java.io.IOException e) {
                    throw new IllegalStateException("Cannot read history", e);
                }
            }, user);
    }

    public void clear(String user) {
        db.update("DELETE FROM history WHERE username=?", user);
    }
}
