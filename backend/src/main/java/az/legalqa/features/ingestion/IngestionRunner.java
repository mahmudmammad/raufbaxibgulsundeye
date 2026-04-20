package az.legalqa.features.ingestion;

import az.legalqa.features.ingestion.IngestionService.LawSpec;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * CLI entry point.
 *
 * <p>HTML: ./gradlew bootRun --args="ingest https://e-qanun.az/framework/897 'Əmək Məcəlləsi'"
 *
 * <p>PDF: ./gradlew bootRun --args="ingest-pdf /path/to/file.pdf 'Cinayət Məcəlləsi'
 * https://e-qanun.az/framework/46947 1999-12-30"
 */
@Component
class IngestionRunner implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(IngestionRunner.class);

  private final IngestionService service;
  private final PdfArticleParser pdfParser;

  IngestionRunner(IngestionService service, PdfArticleParser pdfParser) {
    this.service = service;
    this.pdfParser = pdfParser;
  }

  @Override
  public void run(ApplicationArguments args) {
    List<String> nonOption = args.getNonOptionArgs();
    if (nonOption.contains("ingest")) {
      runHtmlIngest(nonOption.stream().filter(a -> !a.equals("ingest")).toList());
    } else if (nonOption.contains("ingest-pdf")) {
      runPdfIngest(nonOption.stream().filter(a -> !a.equals("ingest-pdf")).toList());
    }
  }

  private void runHtmlIngest(List<String> rest) {
    if (rest.size() < 2) {
      log.error("Usage: ingest <url> <nameAz> [nameRu] [nameEn]");
      return;
    }
    String url = rest.get(0);
    String nameAz = rest.get(1);
    String nameRu = rest.size() > 2 ? rest.get(2) : null;
    String nameEn = rest.size() > 3 ? rest.get(3) : null;

    var spec = new LawSpec(nameAz, nameRu, nameEn, nameAz, url, LocalDate.now());
    var result = service.ingest(spec);
    log.info(
        "Done — lawId={} totalParsed={} newlyIngested={}",
        result.lawId(),
        result.totalParsed(),
        result.newlyIngested());
  }

  private void runPdfIngest(List<String> rest) {
    if (rest.size() < 3) {
      log.error("Usage: ingest-pdf <path> <nameAz> <sourceUrl> [enactedAt yyyy-MM-dd]");
      return;
    }
    String path = rest.get(0);
    String nameAz = rest.get(1);
    String sourceUrl = rest.get(2);
    LocalDate enactedAt = rest.size() > 3 ? LocalDate.parse(rest.get(3)) : LocalDate.now();

    try {
      List<ParsedArticle> articles = pdfParser.parse(path);
      log.info("Parsed {} articles from PDF: {}", articles.size(), path);
      var spec = new LawSpec(nameAz, null, null, nameAz, sourceUrl, enactedAt);
      var result = service.ingestArticles(spec, articles);
      log.info(
          "Done — lawId={} totalParsed={} newlyIngested={}",
          result.lawId(),
          result.totalParsed(),
          result.newlyIngested());
    } catch (Exception e) {
      log.error("PDF ingestion failed: {}", e.getMessage(), e);
    }
  }
}
