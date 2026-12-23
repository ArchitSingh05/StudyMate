package study.dto;

import study.model.Passage;
import java.util.List;

/** Spring converts this record to the JSON the browser reads. */
public record AnswerResponse(String answer, List<Passage> sources) {}
