package az.legalqa.features.ingestion;

import az.legalqa.features.corpus.Article;
import az.legalqa.features.corpus.ArticleRepository;
import az.legalqa.features.corpus.Law;
import az.legalqa.features.corpus.LawRepository;
import az.legalqa.lib.TextNormalizer;
import az.legalqa.lib.UuidV7;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IngestionService {

  private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

  private final LawFetcher fetcher;
  private final ArticleParser parser;
  private final EmbeddingClient embedder;
  private final ArticleEmbeddingWriter embeddingWriter;
  private final LawRepository lawRepo;
  private final ArticleRepository articleRepo;
  private final JdbcAggregateTemplate jdbcInsert;

  IngestionService(
      LawFetcher fetcher,
      ArticleParser parser,
      EmbeddingClient embedder,
      ArticleEmbeddingWriter embeddingWriter,
      LawRepository lawRepo,
      ArticleRepository articleRepo,
      JdbcAggregateTemplate jdbcInsert) {
    this.fetcher = fetcher;
    this.parser = parser;
    this.embedder = embedder;
    this.embeddingWriter = embeddingWriter;
    this.lawRepo = lawRepo;
    this.articleRepo = articleRepo;
    this.jdbcInsert = jdbcInsert;
  }

  // Not @Transactional — commits per batch so rate-limit failures preserve progress.
  // Re-running is safe: content-hash check skips already-stored articles.
  public IngestionResult ingestArticles(LawSpec spec, List<ParsedArticle> parsed) {
    log.info("Starting ingestion for law: {} ({} articles parsed)", spec.nameAz(), parsed.size());
    Law law = upsertLaw(spec);

    List<Article> toEmbed = new ArrayList<>();

    for (ParsedArticle p : parsed) {
      String hash = TextNormalizer.sha256(p.bodyAz());
      if (articleRepo.existsByContentHash(hash)) {
        log.debug("Skipping unchanged article {}", p.articleNumber());
        continue;
      }
      Article article =
          new Article(
              UuidV7.generate(),
              law.id(),
              spec.nameAz(),
              spec.nameRu(),
              spec.nameEn(),
              p.articleNumber(),
              p.titleAz(),
              p.bodyAz(),
              p.parentPath(),
              spec.enactedAt(),
              null,
              spec.sourceUrl() + "#" + p.articleNumber(),
              hash);
      jdbcInsert.insert(article);
      toEmbed.add(article);
    }

    if (!toEmbed.isEmpty()) {
      log.info("Embedding {} new articles", toEmbed.size());
      List<String> texts = toEmbed.stream().map(a -> TextNormalizer.normalize(a.bodyAz())).toList();
      List<float[]> embeddings = embedder.embed(texts, "search_document");
      for (int i = 0; i < toEmbed.size(); i++) {
        embeddingWriter.write(toEmbed.get(i).id(), embeddings.get(i));
      }
    }

    int newCount = toEmbed.size();
    log.info("Ingestion complete: {} new, {} skipped", newCount, parsed.size() - newCount);
    return new IngestionResult(law.id(), parsed.size(), newCount);
  }

  @Transactional
  public IngestionResult ingest(LawSpec spec) {
    log.info("Starting ingestion for law: {}", spec.nameAz());

    String html = fetcher.fetch(spec.sourceUrl());
    List<ParsedArticle> parsed = parser.parse(html);
    log.info("Parsed {} articles from {}", parsed.size(), spec.sourceUrl());

    Law law = upsertLaw(spec);

    List<UUID> newArticleIds = new ArrayList<>();
    List<String> textsToEmbed = new ArrayList<>();

    for (ParsedArticle p : parsed) {
      String hash = TextNormalizer.sha256(p.bodyAz());
      if (articleRepo.existsByContentHash(hash)) {
        log.debug("Skipping unchanged article {}", p.articleNumber());
        continue;
      }
      Article article =
          new Article(
              UuidV7.generate(),
              law.id(),
              spec.nameAz(),
              spec.nameRu(),
              spec.nameEn(),
              p.articleNumber(),
              p.titleAz(),
              p.bodyAz(),
              p.parentPath(),
              spec.enactedAt(),
              null,
              spec.sourceUrl() + "#" + p.articleNumber(),
              hash);
      jdbcInsert.insert(article);
      newArticleIds.add(article.id());
      textsToEmbed.add(TextNormalizer.normalize(p.bodyAz()));
    }

    if (!newArticleIds.isEmpty()) {
      log.info("Embedding {} new articles", newArticleIds.size());
      List<float[]> embeddings = embedder.embed(textsToEmbed, "search_document");
      for (int i = 0; i < newArticleIds.size(); i++) {
        embeddingWriter.write(newArticleIds.get(i), embeddings.get(i));
      }
    }

    log.info(
        "Ingestion complete: {} new, {} skipped",
        newArticleIds.size(),
        parsed.size() - newArticleIds.size());
    return new IngestionResult(law.id(), parsed.size(), newArticleIds.size());
  }

  private Law upsertLaw(LawSpec spec) {
    return lawRepo
        .findBySourceUrl(spec.sourceUrl())
        .orElseGet(
            () -> {
              Law law =
                  new Law(
                      UuidV7.generate(),
                      spec.nameAz(),
                      spec.nameRu(),
                      spec.nameEn(),
                      spec.shortName(),
                      spec.sourceUrl(),
                      spec.enactedAt(),
                      Instant.now());
              return jdbcInsert.insert(law);
            });
  }

  public record LawSpec(
      String nameAz,
      String nameRu,
      String nameEn,
      String shortName,
      String sourceUrl,
      java.time.LocalDate enactedAt) {}

  public record IngestionResult(UUID lawId, int totalParsed, int newlyIngested) {}
}
