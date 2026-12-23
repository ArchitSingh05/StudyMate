package study.dto;

import java.util.List;

/** For a quiz, answer must be one of the four choices. Sources start at 1. */
public record StudyCard(String front, String answer, List<String> choices, int source) {}
