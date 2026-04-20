package az.legalqa.features.corpus;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.CrudRepository;

public interface ArticleRepository extends CrudRepository<Article, UUID> {

  boolean existsByContentHash(String contentHash);

  List<Article> findByLawId(UUID lawId);
}
