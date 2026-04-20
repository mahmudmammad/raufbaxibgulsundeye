package az.legalqa.features.corpus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class CorpusQueryService {

  private final LawRepository lawRepo;
  private final ArticleRepository articleRepo;

  CorpusQueryService(LawRepository lawRepo, ArticleRepository articleRepo) {
    this.lawRepo = lawRepo;
    this.articleRepo = articleRepo;
  }

  public List<Law> listLaws() {
    var result = new ArrayList<Law>();
    lawRepo.findAll().forEach(result::add);
    return result;
  }

  public Optional<Article> findArticle(UUID id) {
    return articleRepo.findById(id);
  }
}
