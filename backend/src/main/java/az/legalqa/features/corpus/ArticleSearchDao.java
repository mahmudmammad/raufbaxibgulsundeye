package az.legalqa.features.corpus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class ArticleSearchDao {

  private final NamedParameterJdbcTemplate jdbc;

  ArticleSearchDao(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public List<Article> vectorSearch(
      float[] queryEmbedding, int limit, UUID lawId, LocalDate asOfDate) {
    var params = new MapSqlParameterSource();
    params.addValue("vec", toVectorLiteral(queryEmbedding));
    params.addValue("limit", limit);
    String filters = filterClause(params, lawId, asOfDate);
    String sql =
        "SELECT * FROM articles WHERE embedding IS NOT NULL"
            + (filters.isEmpty() ? "" : " AND " + filters)
            + " ORDER BY embedding <=> CAST(:vec AS vector) LIMIT :limit";
    return jdbc.query(sql, params, ArticleSearchDao::mapRow);
  }

  public List<Article> ftsSearch(String query, int limit, UUID lawId, LocalDate asOfDate) {
    var params = new MapSqlParameterSource();
    params.addValue("query", query);
    params.addValue("limit", limit);
    String filters = filterClause(params, lawId, asOfDate);
    String tsq = "plainto_tsquery('simple', immutable_unaccent(lower(:query)))";
    String sql =
        "SELECT * FROM articles WHERE body_fts @@ "
            + tsq
            + (filters.isEmpty() ? "" : " AND " + filters)
            + " ORDER BY ts_rank(body_fts, "
            + tsq
            + ") DESC LIMIT :limit";
    return jdbc.query(sql, params, ArticleSearchDao::mapRow);
  }

  private String filterClause(MapSqlParameterSource params, UUID lawId, LocalDate asOfDate) {
    var conditions = new ArrayList<String>();
    if (lawId != null) {
      conditions.add("law_id = :lawId");
      params.addValue("lawId", lawId);
    }
    if (asOfDate != null) {
      conditions.add("enacted_at <= :asOfDate");
      params.addValue("asOfDate", asOfDate);
    }
    return String.join(" AND ", conditions);
  }

  private static String toVectorLiteral(float[] arr) {
    var sb = new StringBuilder("[");
    for (int i = 0; i < arr.length; i++) {
      if (i > 0) sb.append(',');
      sb.append(arr[i]);
    }
    return sb.append(']').toString();
  }

  private static Article mapRow(ResultSet rs, int n) throws SQLException {
    return new Article(
        rs.getObject("id", UUID.class),
        rs.getObject("law_id", UUID.class),
        rs.getString("law_name_az"),
        rs.getString("law_name_ru"),
        rs.getString("law_name_en"),
        rs.getString("article_number"),
        rs.getString("title_az"),
        rs.getString("body_az"),
        rs.getString("parent_path"),
        rs.getObject("enacted_at", LocalDate.class),
        rs.getObject("last_amended_at", LocalDate.class),
        rs.getString("source_url"),
        rs.getString("content_hash"));
  }
}
