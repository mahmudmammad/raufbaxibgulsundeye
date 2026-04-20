package az.legalqa.features.retrieval;

import az.legalqa.config.AnthropicProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class QueryRewriter {

  private static final Logger log = LoggerFactory.getLogger(QueryRewriter.class);

  private static final String SYSTEM_PROMPT =
      """
      You are a legal query normalizer for Azerbaijani law.
      The user's query may be informal, colloquial, or written in Latin transliteration without
      special Azerbaijani characters (ə, ş, ç, ğ, ı, ö, ü, etc.).

      Rewrite the query as a clear, formal legal question in proper Azerbaijani.
      - Restore missing special characters (e.g. "adam" → "adam", "bicaqladim" → "bıçaqladım")
      - Replace colloquial phrasing with legal terminology
      - Keep the intent of the original question intact
      - Return ONLY the rewritten question — no explanation, no prefix, no quotes.
      """;

  private final RestClient anthropicRestClient;
  private final AnthropicProperties props;

  QueryRewriter(RestClient anthropicRestClient, AnthropicProperties props) {
    this.anthropicRestClient = anthropicRestClient;
    this.props = props;
  }

  public String rewrite(String question) {
    try {
      MessagesResponse response =
          anthropicRestClient
              .post()
              .uri("/messages")
              .body(
                  new MessagesRequest(
                      props.rewriteModel(),
                      256,
                      SYSTEM_PROMPT,
                      List.of(new Message("user", question))))
              .retrieve()
              .body(MessagesResponse.class);

      if (response == null || response.content() == null || response.content().isEmpty()) {
        return question;
      }

      String rewritten = response.content().get(0).text().strip();
      log.info("Query rewritten: [{}] → [{}]", question, rewritten);
      return rewritten.isEmpty() ? question : rewritten;
    } catch (Exception e) {
      log.warn("Query rewrite failed, using original: {}", e.getMessage());
      return question;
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
