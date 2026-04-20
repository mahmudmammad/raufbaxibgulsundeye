package az.legalqa.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "anthropic")
public record AnthropicProperties(
    @NotBlank String apiKey,
    @NotBlank String model,
    @NotBlank String rewriteModel,
    @Positive int timeoutSeconds) {}
