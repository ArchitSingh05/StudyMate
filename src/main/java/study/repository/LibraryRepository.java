package study.repository;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import study.dto.DocumentSummary;
import study.model.Passage;

/** Stores only extracted passages. The original upload is discarded. */
@Repository
public class LibraryRepository {
    private final JdbcTemplate db;

    private final study.service.SemanticSearch vectors;

    private String user() {
        return org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
    }

    public LibraryRepository(JdbcTemplate db, study.service.SemanticSearch vectors) {
        this.vectors = vectors;
        this.db = db;
    }

    @Transactional
    public DocumentSummary save(String name, String digest, List<Passage> passages) {
        db.update("INSERT INTO documents(name, digest, username) VALUES (?, ?, ?)", name, digest, user());
        long id = db.queryForObject("SELECT id FROM documents WHERE digest = ? AND username=?", Long.class, digest, user());
        db.batchUpdate("INSERT INTO passages(document_id, page_number, excerpt, embedding) VALUES (?, ?, ?, ?)",
            passages, 100, (statement, passage) -> {
                statement.setLong(1, id);
                statement.setInt(2, passage.page());
                statement.setString(3, passage.text());
                statement.setBytes(4, vectors.encode(passage.text()));
            });
        return new DocumentSummary(id, name, passages.size());
    }

    public List<DocumentSummary> list() {
        return db.query("""
            SELECT d.id, d.name, COUNT(*) AS chunks
            FROM documents d JOIN passages p ON d.id = p.document_id
            WHERE d.username = ? GROUP BY d.id, d.name ORDER BY d.id DESC
            """, (row, i) -> new DocumentSummary(row.getLong(1), row.getString(2), row.getInt(3)), user());
    }

    public List<Passage> read(List<Long> ids) {
        // Only placeholders are inserted into SQL. Values are bound separately.
        String slots = String.join(",", Collections.nCopies(ids.size(), "?"));
        var parameters = new ArrayList<Object>(ids);
        parameters.add(user());
        return db.query("""
            SELECT p.page_number, p.excerpt, d.name, p.embedding FROM passages p
            JOIN documents d ON p.document_id = d.id
            WHERE d.id IN (%s) AND d.username=? ORDER BY p.id
            """.formatted(slots), (row, i) ->
                new Passage(row.getInt(1), row.getString(2), row.getString(3), vectors.decode(row.getBytes(4))), parameters.toArray());
    }

    public boolean delete(long id) {
        return db.update("DELETE FROM documents WHERE id = ? AND username=?", id, user()) == 1;
    }
}
