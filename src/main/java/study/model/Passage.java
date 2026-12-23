package study.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

/** Vectors stay on the server. Only the excerpt and attribution reach the browser. */
public record Passage(int page, String text, String document, @JsonIgnore float[] vector) {
    public Passage(int page, String text) { this(page, text, "Uploaded notes", null); }
}
