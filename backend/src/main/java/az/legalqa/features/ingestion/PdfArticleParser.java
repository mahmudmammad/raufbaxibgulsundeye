package az.legalqa.features.ingestion;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Component
public class PdfArticleParser {

  // Matches "Maddə 12." or "Maddə 12-1." or "Maddə 12.1." at start of a line
  private static final Pattern ARTICLE_START =
      Pattern.compile("^Madd[əe]\\s+(\\d+[\\d.\\-]*)\\.(.*)", Pattern.DOTALL);

  // Page header patterns to strip (e-qanun.az HTML-to-PDF format)
  private static final Pattern PAGE_HEADER =
      Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{2},\\s*\\d{2}:\\d{2}.*", Pattern.CASE_INSENSITIVE);
  private static final Pattern PAGE_FOOTER =
      Pattern.compile("^Page \\d+ of \\d+https?://.*", Pattern.CASE_INSENSITIVE);

  // Fixes spaced-out characters from PDF kerning: "h ü q u q" → "hüquq"
  // Pattern: 2+ single chars each followed by a space, ending with a single char
  private static final Pattern SPACED_CHARS =
      Pattern.compile("(?<=\\s|^)(\\S ){2,}\\S(?=\\s|$)");

  public List<ParsedArticle> parse(String pdfPath) throws IOException {
    String raw = extractText(pdfPath);
    String cleaned = cleanPageArtifacts(raw);
    return splitIntoArticles(cleaned);
  }

  private String extractText(String path) throws IOException {
    try (PDDocument doc = org.apache.pdfbox.Loader.loadPDF(new File(path))) {
      PDFTextStripper stripper = new PDFTextStripper();
      stripper.setSortByPosition(true);
      return stripper.getText(doc);
    }
  }

  private String cleanPageArtifacts(String text) {
    StringBuilder sb = new StringBuilder();
    for (String line : text.split("\n")) {
      String trimmed = line.strip();
      if (PAGE_HEADER.matcher(trimmed).matches()) continue;
      if (PAGE_FOOTER.matcher(trimmed).matches()) continue;
      sb.append(trimmed).append("\n");
    }
    // Fix spaced-out characters from PDF encoding
    String result = sb.toString();
    result = fixSpacedChars(result);
    return result;
  }

  private String fixSpacedChars(String text) {
    Matcher m = SPACED_CHARS.matcher(text);
    StringBuffer sb = new StringBuffer();
    while (m.find()) {
      String spaced = m.group();
      String fixed = spaced.replace(" ", "");
      m.appendReplacement(sb, Matcher.quoteReplacement(fixed));
    }
    m.appendTail(sb);
    return sb.toString();
  }

  private List<ParsedArticle> splitIntoArticles(String text) {
    List<ParsedArticle> articles = new ArrayList<>();
    String[] lines = text.split("\n");

    String currentNumber = null;
    String currentTitle = null;
    StringBuilder currentBody = new StringBuilder();

    for (String line : lines) {
      Matcher m = ARTICLE_START.matcher(line.strip());
      if (m.matches()) {
        // Save previous article
        if (currentNumber != null) {
          String body = currentBody.toString().strip();
          if (!body.isEmpty()) {
            articles.add(new ParsedArticle(currentNumber, currentTitle, body, null));
          }
        }
        currentNumber = m.group(1);
        String rest = m.group(2).strip();
        // First non-empty content on the same line is the title if it looks like a title
        // (no digits at start, reasonably short, no clause pattern like "1.1.")
        if (!rest.isEmpty() && rest.length() < 200 && !rest.matches("^\\d.*")) {
          currentTitle = rest;
          currentBody = new StringBuilder();
        } else {
          currentTitle = null;
          currentBody = new StringBuilder(rest.isEmpty() ? "" : rest + "\n");
        }
      } else if (currentNumber != null) {
        String stripped = line.strip();
        if (!stripped.isEmpty()) {
          currentBody.append(stripped).append("\n");
        }
      }
    }

    // Save last article
    if (currentNumber != null) {
      String body = currentBody.toString().strip();
      if (!body.isEmpty()) {
        articles.add(new ParsedArticle(currentNumber, currentTitle, body, null));
      }
    }

    return articles;
  }
}
