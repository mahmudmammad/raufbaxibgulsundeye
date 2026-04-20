package az.legalqa.api;

import az.legalqa.features.answering.AnswerResponse;
import az.legalqa.features.answering.AnswerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AskController {

  private final AnswerService answerService;

  AskController(AnswerService answerService) {
    this.answerService = answerService;
  }

  @PostMapping("/ask")
  public AnswerResponse ask(@RequestBody @Valid AskRequest request) {
    return answerService.answer(request.question(), request.lawFilter(), request.asOfDate());
  }
}
