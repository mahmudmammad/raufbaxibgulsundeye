package az.legalqa.features.answering;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class CitationValidator {

  private static final Logger log = LoggerFactory.getLogger(CitationValidator.class);

  record ValidationResult(boolean allValid, List<Citation> validCitations) {}

  ValidationResult validate(LlmAnswer answer, Set<UUID> retrievedIds) {
    if (answer.citations() == null || answer.citations().isEmpty()) {
      return new ValidationResult(true, List.of());
    }

    List<Citation> valid =
        answer.citations().stream()
            .filter(
                c -> {
                  try {
                    return retrievedIds.contains(UUID.fromString(c.articleId()));
                  } catch (IllegalArgumentException e) {
                    log.warn("Non-UUID articleId in citation: {}", c.articleId());
                    return false;
                  }
                })
            .toList();

    boolean allValid = valid.size() == answer.citations().size();
    if (!allValid) {
      log.warn("Citation check: {}/{} valid", valid.size(), answer.citations().size());
    }
    return new ValidationResult(allValid, valid);
  }
}
