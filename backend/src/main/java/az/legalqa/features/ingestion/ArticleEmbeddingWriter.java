package az.legalqa.features.ingestion;

import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
class ArticleEmbeddingWriter {

  private final NamedParameterJdbcTemplate jdbc;

  ArticleEmbeddingWriter(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  void write(UUID articleId, float[] embedding) {
    String vectorLiteral =
        "["
            + Arrays.stream(toBoxed(embedding))
                .map(Object::toString)
                .collect(Collectors.joining(","))
            + "]";
    jdbc.update(
        "UPDATE articles SET embedding = CAST(:emb AS vector) WHERE id = :id",
        new MapSqlParameterSource("emb", vectorLiteral).addValue("id", articleId));
  }

  private Float[] toBoxed(float[] arr) {
    Float[] boxed = new Float[arr.length];
    for (int i = 0; i < arr.length; i++) boxed[i] = arr[i];
    return boxed;
  }
}
