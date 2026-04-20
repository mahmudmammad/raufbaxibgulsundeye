package az.legalqa.api;

import az.legalqa.features.ingestion.IngestionService;
import az.legalqa.features.ingestion.IngestionService.IngestionResult;
import az.legalqa.features.ingestion.IngestionService.LawSpec;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminController {

  private final IngestionService ingestionService;

  AdminController(IngestionService ingestionService) {
    this.ingestionService = ingestionService;
  }

  @PostMapping("/ingest")
  IngestionResult ingest(@RequestBody @Valid IngestRequest request) {
    var spec =
        new LawSpec(
            request.nameAz(),
            request.nameRu(),
            request.nameEn(),
            request.nameAz(),
            request.sourceUrl(),
            request.enactedAt() != null ? request.enactedAt() : LocalDate.now());
    return ingestionService.ingest(spec);
  }

  record IngestRequest(
      @NotBlank String nameAz,
      String nameRu,
      String nameEn,
      @NotBlank String sourceUrl,
      LocalDate enactedAt) {}
}
