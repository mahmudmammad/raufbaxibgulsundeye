package az.legalqa.features.answering;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
record LlmAnswer(String answer, List<Citation> citations, String confidence, String limitations) {}
