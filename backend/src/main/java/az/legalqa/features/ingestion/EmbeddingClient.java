package az.legalqa.features.ingestion;

import az.legalqa.config.CohereProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EmbeddingClient {

  private static final Logger log = LoggerFactory.getLogger(EmbeddingClient.class);
  private static final int BATCH_SIZE = 48;
  private static final long INTER_BATCH_DELAY_MS = 3000;

  private final RestClient cohereClient;
  private final CohereProperties props;

  EmbeddingClient(RestClient cohereRestClient, CohereProperties props) {
    this.cohereClient = cohereRestClient;
    this.props = props;
  }

  /** Embed texts in batches. inputType must be "search_document" or "search_query". */
  public List<float[]> embed(List<String> texts, String inputType) {
    List<float[]> all = new ArrayList<>(texts.size());
    for (int i = 0; i < texts.size(); i += BATCH_SIZE) {
      List<String> batch = texts.subList(i, Math.min(i + BATCH_SIZE, texts.size()));
      log.info(
          "Embedding batch {}/{} ({} texts)",
          i / BATCH_SIZE + 1,
          (texts.size() + BATCH_SIZE - 1) / BATCH_SIZE,
          batch.size());
      EmbedResponse response =
          cohereClient
              .post()
              .uri("/embed")
              .body(new EmbedRequest(props.embedModel(), batch, inputType, List.of("float")))
              .retrieve()
              .body(EmbedResponse.class);
      if (response == null || response.embeddings() == null) {
        throw new IllegalStateException("Empty embed response from Cohere");
      }
      for (List<Float> vec : response.embeddings().floatValues()) {
        float[] arr = new float[vec.size()];
        for (int j = 0; j < vec.size(); j++) arr[j] = vec.get(j);
        all.add(arr);
      }
      // Respect free-tier rate limit between batches
      if (i + BATCH_SIZE < texts.size()) {
        try {
          Thread.sleep(INTER_BATCH_DELAY_MS);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      }
    }
    return all;
  }

  record EmbedRequest(
      String model,
      List<String> texts,
      @JsonProperty("input_type") String inputType,
      @JsonProperty("embedding_types") List<String> embeddingTypes) {}

  record EmbedResponse(EmbeddingData embeddings) {
    record EmbeddingData(@JsonProperty("float") List<List<Float>> floatValues) {}
  }
}
