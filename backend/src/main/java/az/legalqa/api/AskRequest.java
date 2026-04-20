package az.legalqa.api;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.UUID;

public record AskRequest(
    @NotBlank String question, String language, UUID lawFilter, LocalDate asOfDate) {}
