package az.legalqa.features.retrieval;

import az.legalqa.config.CohereProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class CohereRerankClient {

  private static final Logger log = LoggerFactory.getLogger(CohereRerankClient.class);

  private final RestClient cohereClient;
  private final CohereProperties props;

  CohereRerankClient(RestClient cohereRestClient, CohereProperties props) {
    this.cohereClient = cohereRestClient;
    this.props = props;
  }

  List<RerankResult> rerank(String query, List<String> documents, int topN) {
    log.info("Reranking {} documents", documents.size());
    RerankResponse response =
        cohereClient
            .post()
            .uri("/rerank")
            .body(new RerankRequest(props.rerankModel(), query, documents, topN))
            .retrieve()
            .body(RerankResponse.class);
    if (response == null || response.results() == null) {
      throw new IllegalStateException("Empty rerank response from Cohere");
    }
    return response.results();
  }

  record RerankResult(int index, @JsonProperty("relevance_score") double relevanceScore) {}

  private record RerankRequest(
      String model, String query, List<String> documents, @JsonProperty("top_n") int topN) {}

  private record RerankResponse(List<RerankResult> results) {}
}
