package az.legalqa.features.ingestion;

/** Intermediate DTO produced by ArticleParser before persistence. */
public record ParsedArticle(
    String articleNumber, String titleAz, String bodyAz, String parentPath) {}
