package az.legalqa.features.ingestion;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

import az.legalqa.LegalQaApplication;
import az.legalqa.features.corpus.ArticleRepository;
import az.legalqa.features.corpus.LawRepository;
import az.legalqa.features.ingestion.IngestionService.LawSpec;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
@SpringBootTest(classes = LegalQaApplication.class)
class IngestionIntegrationTest {

  @Container
  static PostgreSQLContainer<?> postgres =
      new PostgreSQLContainer<>(
              DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"))
          .withDatabaseName("legalqa")
          .withUsername("legalqa")
          .withPassword("legalqa");

  @RegisterExtension static WireMockExtension wireMock = WireMockExtension.newInstance().build();

  @DynamicPropertySource
  static void overrideProps(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", postgres::getJdbcUrl);
    registry.add("spring.datasource.username", postgres::getUsername);
    registry.add("spring.datasource.password", postgres::getPassword);
    registry.add("cohere.api-key", () -> "test-key");
    registry.add("anthropic.api-key", () -> "test-key");
    registry.add("cohere.base-url", () -> wireMock.baseUrl());
  }

  @Autowired IngestionService ingestionService;
  @Autowired LawRepository lawRepo;
  @Autowired ArticleRepository articleRepo;
  @Autowired JdbcTemplate jdbc;

  private static final String SAMPLE_LAW_HTML =
      """
      <html><body>
        <p>Maddə 1. Məqsəd</p>
        <p>Bu qanun işçilərin hüquqlarını müəyyən edir.</p>
        <p>Maddə 2. Əhatə dairəsi</p>
        <p>Bu qanun bütün işçilərə şamil edilir.</p>
      </body></html>
      """;

  // Fake 1024-dim embedding (all zeros — shape is what matters in tests)
  private static final String FAKE_EMBED_RESPONSE =
      """
      {
        "embeddings": {
          "float": [%s, %s]
        }
      }
      """
          .formatted(zeros(1024), zeros(1024));

  @BeforeEach
  void resetDatabase() {
    jdbc.execute("DELETE FROM articles");
    jdbc.execute("DELETE FROM laws");
  }

  @BeforeEach
  void stubWireMock() {
    wireMock.stubFor(post(urlEqualTo("/embed")).willReturn(okJson(FAKE_EMBED_RESPONSE)));
    wireMock.stubFor(
        get(urlEqualTo("/test-law"))
            .willReturn(okForContentType("text/html; charset=utf-8", SAMPLE_LAW_HTML)));
  }

  @Test
  void ingestsLawAndCreatesArticlesWithEmbeddings() {
    var spec =
        new LawSpec(
            "Test Qanunu",
            null,
            null,
            "Test",
            wireMock.baseUrl() + "/test-law",
            LocalDate.of(2020, 1, 1));

    // Override cohere base URL to WireMock
    var result = ingestionService.ingest(spec);

    assertThat(result.totalParsed()).isEqualTo(2);
    assertThat(result.newlyIngested()).isEqualTo(2);
    assertThat(lawRepo.findBySourceUrl(spec.sourceUrl())).isPresent();

    var articles = articleRepo.findByLawId(result.lawId());
    assertThat(articles).hasSize(2);
    assertThat(articles).extracting(a -> a.articleNumber()).containsExactlyInAnyOrder("1", "2");
  }

  @Test
  void skipsUnchangedArticlesOnReingestion() {
    var spec =
        new LawSpec(
            "Test Qanunu 2",
            null,
            null,
            "Test2",
            wireMock.baseUrl() + "/test-law",
            LocalDate.of(2020, 1, 1));

    var first = ingestionService.ingest(spec);
    var second = ingestionService.ingest(spec);

    assertThat(first.newlyIngested()).isEqualTo(2);
    assertThat(second.newlyIngested()).isEqualTo(0);
    assertThat(second.totalParsed()).isEqualTo(2);
  }

  private static String zeros(int n) {
    return "[" + "0.0,".repeat(n - 1) + "0.0]";
  }
}
