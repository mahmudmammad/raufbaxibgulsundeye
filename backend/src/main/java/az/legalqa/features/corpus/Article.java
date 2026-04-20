package az.legalqa.features.corpus;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

// embedding is omitted — it is vector(1024) and written via custom SQL in ArticleEmbeddingWriter.
// body_fts is omitted — it is a generated column that Postgres maintains automatically.
@Table("articles")
public record Article(
    @Id UUID id,
    UUID lawId,
    String lawNameAz,
    String lawNameRu,
    String lawNameEn,
    String articleNumber,
    String titleAz,
    String bodyAz,
    String parentPath,
    LocalDate enactedAt,
    LocalDate lastAmendedAt,
    String sourceUrl,
    String contentHash) {}
