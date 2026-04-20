package az.legalqa.api;

import az.legalqa.features.corpus.Article;
import az.legalqa.features.corpus.CorpusQueryService;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class ArticleController {

  private final CorpusQueryService corpusQueryService;

  ArticleController(CorpusQueryService corpusQueryService) {
    this.corpusQueryService = corpusQueryService;
  }

  @GetMapping("/articles/{id}")
  public ResponseEntity<Article> getArticle(@PathVariable UUID id) {
    return corpusQueryService
        .findArticle(id)
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
  }
}
