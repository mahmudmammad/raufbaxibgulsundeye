package az.legalqa.features.answering;

import az.legalqa.features.retrieval.CandidateArticle;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class PromptBuilder {

  private static final String SYSTEM_BASE =
      """
      You are a legal information assistant specializing in Azerbaijani law.
      You will be given retrieved article texts from official Azerbaijani legislation.

      STRICT RULES — follow these without exception:
      1. Answer ONLY from the provided articles. If they do not cover the question, say so explicitly.
      2. Every substantive claim must reference the specific article by exact law name and article number.
      3. Do NOT invent article numbers, law names, or dates. If uncertain, omit.
      4. Respond in the language of the user's question. If mixed, respond in Azerbaijani.
      5. Never give strategic legal advice. Describe what the law says; leave decisions to the user.
      6. Always include a brief disclaimer that this is legal information, not legal advice.

      CITATION RULE: The articleId in each citation MUST be the exact UUID from the context below.
      Citing anything outside the RETRIEVED ARTICLES section is forbidden.

      Return ONLY valid JSON — no markdown, no code fences, no explanation outside the JSON:
      {
        "answer": "...",
        "citations": [
          {
            "lawName": "exact law name from context",
            "articleNumber": "exact article number from context",
            "articleId": "exact UUID from context",
            "quotedSpan": "short direct quote supporting the claim"
          }
        ],
        "confidence": "HIGH",
        "limitations": "optional — omit key entirely if not needed"
      }
      confidence is HIGH when articles directly answer the question, MEDIUM when partial, LOW when tangential.
      """;

  private static final String RETRY_ADDITION =
      """

      CRITICAL CORRECTION: Your previous response cited article IDs not present in the context.
      You MUST use ONLY the UUIDs listed under ID: in the RETRIEVED ARTICLES below. No exceptions.
      """;

  String buildSystemPrompt(boolean isRetry) {
    return isRetry ? SYSTEM_BASE + RETRY_ADDITION : SYSTEM_BASE;
  }

  String buildUserMessage(String question, List<CandidateArticle> candidates) {
    var sb = new StringBuilder("RETRIEVED ARTICLES:\n\n");
    for (int i = 0; i < candidates.size(); i++) {
      var a = candidates.get(i).article();
      sb.append("[Article ").append(i + 1).append("]\n");
      sb.append("ID: ").append(a.id()).append("\n");
      sb.append("Law: ").append(a.lawNameAz()).append("\n");
      sb.append("Article: ").append(a.articleNumber()).append("\n");
      if (a.titleAz() != null) sb.append("Title: ").append(a.titleAz()).append("\n");
      sb.append("Text:\n").append(a.bodyAz()).append("\n\n");
    }
    sb.append("USER QUESTION:\n").append(question);
    return sb.toString();
  }
}
