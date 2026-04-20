package az.legalqa.features.retrieval;

import az.legalqa.features.corpus.Article;
import az.legalqa.features.corpus.ArticleSearchDao;
import az.legalqa.features.ingestion.EmbeddingClient;
import az.legalqa.lib.TextNormalizer;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class RetrievalService {

  private static final Logger log = LoggerFactory.getLogger(RetrievalService.class);
  private static final int VECTOR_TOP = 50;
  private static final int FTS_TOP = 50;
  private static final int RRF_TOP = 30;
  private static final int RERANK_TOP = 8;
  private static final int RRF_K = 60;
  private static final double SCORE_THRESHOLD = 0.05;

  private final EmbeddingClient embedder;
  private final ArticleSearchDao searchDao;
  private final CohereRerankClient rerankClient;

  RetrievalService(
      EmbeddingClient embedder, ArticleSearchDao searchDao, CohereRerankClient rerankClient) {
    this.embedder = embedder;
    this.searchDao = searchDao;
    this.rerankClient = rerankClient;
  }

  public List<CandidateArticle> retrieve(String question, UUID lawId, LocalDate asOfDate) {
    float[] queryVec =
        embedder.embed(List.of(TextNormalizer.normalize(question)), "search_query").get(0);

    List<Article> vectorResults;
    List<Article> ftsResults;
    try (var exec = Executors.newVirtualThreadPerTaskExecutor()) {
      var vecFuture =
          exec.submit(() -> searchDao.vectorSearch(queryVec, VECTOR_TOP, lawId, asOfDate));
      var ftsFuture = exec.submit(() -> searchDao.ftsSearch(question, FTS_TOP, lawId, asOfDate));
      try {
        vectorResults = vecFuture.get();
        ftsResults = ftsFuture.get();
      } catch (InterruptedException | ExecutionException e) {
        Thread.currentThread().interrupt();
        throw new RuntimeException("Parallel search failed", e);
      }
    }

    log.info("Vector: {} results, FTS: {} results", vectorResults.size(), ftsResults.size());

    List<Article> merged = rrfMerge(vectorResults, ftsResults, RRF_TOP);
    if (merged.isEmpty()) {
      log.info("No candidates after RRF merge");
      return List.of();
    }

    List<String> texts = merged.stream().map(Article::bodyAz).toList();
    List<CohereRerankClient.RerankResult> reranked =
        rerankClient.rerank(question, texts, RERANK_TOP);

    reranked.forEach(r -> log.info("Rerank score {}: article index {}", r.relevanceScore(), r.index()));

    List<CandidateArticle> candidates =
        reranked.stream()
            .filter(r -> r.relevanceScore() >= SCORE_THRESHOLD)
            .map(r -> new CandidateArticle(merged.get(r.index()), r.relevanceScore()))
            .toList();

    log.info("{} candidates above threshold {}", candidates.size(), SCORE_THRESHOLD);
    return candidates;
  }

  // Vector list is weighted 2x over FTS per CLAUDE.md retrieval rules.
  private List<Article> rrfMerge(List<Article> vectorList, List<Article> ftsList, int topN) {
    Map<UUID, Double> scores = new LinkedHashMap<>();
    Map<UUID, Article> byId = new LinkedHashMap<>();

    for (int i = 0; i < vectorList.size(); i++) {
      Article a = vectorList.get(i);
      scores.merge(a.id(), 2.0 / (RRF_K + i + 1), Double::sum);
      byId.put(a.id(), a);
    }
    for (int i = 0; i < ftsList.size(); i++) {
      Article a = ftsList.get(i);
      scores.merge(a.id(), 1.0 / (RRF_K + i + 1), Double::sum);
      byId.put(a.id(), a);
    }

    return scores.entrySet().stream()
        .sorted(Map.Entry.<UUID, Double>comparingByValue().reversed())
        .limit(topN)
        .map(e -> byId.get(e.getKey()))
        .toList();
  }
}
