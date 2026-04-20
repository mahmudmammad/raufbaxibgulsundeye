package az.legalqa.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "cohere")
public record CohereProperties(
    @NotBlank String apiKey,
    @NotBlank String embedModel,
    @NotBlank String rerankModel,
    @Positive int timeoutSeconds) {}
