package az.legalqa.features.answering;

import az.legalqa.features.retrieval.CandidateArticle;
import az.legalqa.features.retrieval.QueryRewriter;
import az.legalqa.features.retrieval.RetrievalService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AnswerService {

  private static final Logger log = LoggerFactory.getLogger(AnswerService.class);
  private static final int TOKEN_BUDGET = 6000;

  private final RetrievalService retrievalService;
  private final QueryRewriter queryRewriter;
  private final PromptBuilder promptBuilder;
  private final AnthropicClient anthropicClient;
  private final CitationValidator citationValidator;

  AnswerService(
      RetrievalService retrievalService,
      QueryRewriter queryRewriter,
      PromptBuilder promptBuilder,
      AnthropicClient anthropicClient,
      CitationValidator citationValidator) {
    this.retrievalService = retrievalService;
    this.queryRewriter = queryRewriter;
    this.promptBuilder = promptBuilder;
    this.anthropicClient = anthropicClient;
    this.citationValidator = citationValidator;
  }

  public AnswerResponse answer(String question, UUID lawFilter, LocalDate asOfDate) {
    String retrievalQuery = queryRewriter.rewrite(question);
    List<CandidateArticle> candidates =
        retrievalService.retrieve(retrievalQuery, lawFilter, asOfDate);

    if (candidates.isEmpty()) {
      return new AnswerResponse(
          "Bu sual üçün aktual qanun maddəsi tapılmadı. / No relevant legal provisions were found.",
          List.of(),
          "LOW",
          "No articles with sufficient relevance were found in the corpus.");
    }

    candidates = enforceTokenBudget(candidates);
    Set<UUID> retrievedIds =
        candidates.stream().map(c -> c.article().id()).collect(Collectors.toSet());

    String userMessage = promptBuilder.buildUserMessage(question, candidates);
    LlmAnswer answer =
        anthropicClient.complete(promptBuilder.buildSystemPrompt(false), userMessage);
    CitationValidator.ValidationResult validation =
        citationValidator.validate(answer, retrievedIds);

    if (!validation.allValid()) {
      log.warn("First attempt had invalid citations — retrying");
      answer = anthropicClient.complete(promptBuilder.buildSystemPrompt(true), userMessage);
      validation = citationValidator.validate(answer, retrievedIds);
    }

    return buildResponse(answer, validation);
  }

  private List<CandidateArticle> enforceTokenBudget(List<CandidateArticle> candidates) {
    int tokens = 0;
    var result = new ArrayList<CandidateArticle>();
    for (CandidateArticle c : candidates) {
      int estimated = (int) (c.article().bodyAz().length() / 3.5);
      if (!result.isEmpty() && tokens + estimated > TOKEN_BUDGET) {
        log.warn(
            "Token budget ({}) reached — dropping {} lower-ranked articles",
            TOKEN_BUDGET,
            candidates.size() - result.size());
        break;
      }
      tokens += estimated;
      result.add(c);
    }
    return result;
  }

  private AnswerResponse buildResponse(
      LlmAnswer answer, CitationValidator.ValidationResult validation) {
    String confidence = answer.confidence() != null ? answer.confidence() : "LOW";
    String limitations = answer.limitations();

    if (!validation.allValid()) {
      limitations =
          (limitations != null ? limitations + " " : "")
              + "Some cited provisions could not be verified against the retrieved context.";
      confidence = "LOW";
    }

    return new AnswerResponse(
        answer.answer(), validation.validCitations(), confidence, limitations);
  }
}
