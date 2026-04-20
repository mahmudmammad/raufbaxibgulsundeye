package az.legalqa.common;

import java.time.Instant;

public record ErrorResponse(String correlationId, int status, String message, Instant timestamp) {

  static ErrorResponse of(int status, String message) {
    return new ErrorResponse(
        org.slf4j.MDC.get(CorrelationIdFilter.MDC_KEY), status, message, Instant.now());
  }
}
