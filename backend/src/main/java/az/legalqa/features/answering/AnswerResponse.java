package az.legalqa.features.answering;

import java.util.List;

public record AnswerResponse(
    String answer, List<Citation> citations, String confidence, String limitations) {}
