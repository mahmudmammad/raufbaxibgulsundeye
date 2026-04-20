package az.legalqa.features.answering;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Citation(String lawName, String articleNumber, String articleId, String quotedSpan) {}
