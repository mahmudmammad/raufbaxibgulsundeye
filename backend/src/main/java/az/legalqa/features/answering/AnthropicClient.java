package az.legalqa.features.answering;

import az.legalqa.config.AnthropicProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class AnthropicClient {

  private static final Logger log = LoggerFactory.getLogger(AnthropicClient.class);

  private final RestClient anthropicRestClient;
  private final AnthropicProperties props;
  private final ObjectMapper objectMapper;

  AnthropicClient(
      RestClient anthropicRestClient, AnthropicProperties props, ObjectMapper objectMapper) {
    this.anthropicRestClient = anthropicRestClient;
    this.props = props;
    this.objectMapper = objectMapper;
  }

  LlmAnswer complete(String systemPrompt, String userMessage) {
    log.info("Calling Anthropic {}", props.model());
    MessagesResponse response =
        anthropicRestClient
            .post()
            .uri("/messages")
            .body(
                new MessagesRequest(
                    props.model(), 4096, systemPrompt, List.of(new Message("user", userMessage))))
            .retrieve()
            .body(MessagesResponse.class);

    if (response == null || response.content() == null || response.content().isEmpty()) {
      throw new IllegalStateException("Empty response from Anthropic");
    }

    String raw = response.content().get(0).text();
    log.debug("Raw LLM response length: {} chars", raw.length());
    return parseAnswer(raw);
  }

  private LlmAnswer parseAnswer(String raw) {
    try {
      int start = raw.indexOf('{');
      int end = raw.lastIndexOf('}');
      if (start < 0 || end < start) {
        throw new IllegalArgumentException("No JSON object found in LLM response");
      }
      String json = raw.substring(start, end + 1);
      return objectMapper.readValue(json, LlmAnswer.class);
    } catch (Exception e) {
      log.warn("Failed to parse LLM response as JSON: {}", e.getMessage());
      return new LlmAnswer(
          raw, List.of(), "LOW", "Response could not be parsed as structured JSON.");
    }
  }

  private record MessagesRequest(
      String model,
      @JsonProperty("max_tokens") int maxTokens,
      String system,
      List<Message> messages) {}

  private record Message(String role, String content) {}

  private record MessagesResponse(List<ContentBlock> content) {}

  private record ContentBlock(String type, String text) {}
}
