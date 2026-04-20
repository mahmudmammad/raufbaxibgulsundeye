package az.legalqa.features.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ArticleParserTest {

  private final ArticleParser parser = new ArticleParser();

  private static final String SAMPLE_HTML =
      """
      <html><body>
        <p>Əmək Məcəlləsi</p>
        <p>Maddə 1. Qanunun məqsədi</p>
        <p>Bu qanun işçilərin əmək hüquqlarını tənzimləyir.</p>
        <p>İşçi öz hüquqlarını qanunla müdafiə edə bilər.</p>
        <p>Maddə 2. Tərəflər</p>
        <p>İşçi və işəgötürən arasında münasibətlər.</p>
        <p>Maddə 12-1. Xüsusi hallar</p>
        <p>Xüsusi hallarda tətbiq edilən qaydalar.</p>
      </body></html>
      """;

  @Test
  void parsesCorrectNumberOfArticles() {
    List<ParsedArticle> articles = parser.parse(SAMPLE_HTML);
    assertThat(articles).hasSize(3);
  }

  @Test
  void extractsArticleNumbers() {
    List<ParsedArticle> articles = parser.parse(SAMPLE_HTML);
    assertThat(articles).extracting(ParsedArticle::articleNumber).containsExactly("1", "2", "12-1");
  }

  @Test
  void extractsTitleFromHeadingLine() {
    List<ParsedArticle> articles = parser.parse(SAMPLE_HTML);
    assertThat(articles.get(0).titleAz()).isEqualTo("Qanunun məqsədi");
  }

  @Test
  void bodyContainsFollowingParagraphs() {
    List<ParsedArticle> articles = parser.parse(SAMPLE_HTML);
    assertThat(articles.get(0).bodyAz())
        .contains("işçilərin əmək hüquqlarını")
        .contains("qanunla müdafiə edə bilər");
  }

  @Test
  void doesNotIncludeNextArticleHeadingInBody() {
    List<ParsedArticle> articles = parser.parse(SAMPLE_HTML);
    assertThat(articles.get(0).bodyAz()).doesNotContain("Maddə 2");
  }

  @Test
  void handlesHyphenatedArticleNumbers() {
    List<ParsedArticle> articles = parser.parse(SAMPLE_HTML);
    assertThat(articles.get(2).articleNumber()).isEqualTo("12-1");
  }

  @Test
  void returnsEmptyListForHtmlWithNoArticles() {
    List<ParsedArticle> articles =
        parser.parse("<html><body><p>No articles here.</p></body></html>");
    assertThat(articles).isEmpty();
  }
}
