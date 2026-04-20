package az.legalqa.api;

import az.legalqa.features.corpus.CorpusQueryService;
import az.legalqa.features.corpus.Law;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class LawController {

  private final CorpusQueryService corpusQueryService;

  LawController(CorpusQueryService corpusQueryService) {
    this.corpusQueryService = corpusQueryService;
  }

  @GetMapping("/laws")
  public List<Law> listLaws() {
    return corpusQueryService.listLaws();
  }
}
