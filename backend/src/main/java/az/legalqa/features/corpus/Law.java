package az.legalqa.features.corpus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("laws")
public record Law(
    @Id UUID id,
    String nameAz,
    String nameRu,
    String nameEn,
    String shortName,
    String sourceUrl,
    LocalDate enactedAt,
    Instant lastIngestedAt) {}
