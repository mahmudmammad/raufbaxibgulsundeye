package az.legalqa.features.corpus;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.CrudRepository;

public interface LawRepository extends CrudRepository<Law, UUID> {

  Optional<Law> findBySourceUrl(String sourceUrl);
}
