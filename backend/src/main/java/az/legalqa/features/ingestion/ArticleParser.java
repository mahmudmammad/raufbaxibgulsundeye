package az.legalqa.features.ingestion;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

/**
 * Parses e-qanun.az HTML into individual articles.
 *
 * <p>e-qanun.az marks articles with "Maddə N." headings inside paragraph or heading elements. This
 * parser finds those boundaries and groups the following text as the article body.
 */
@Component
public class ArticleParser {

  // Matches "Maddə 1.", "Maddə 12-1.", "Maddə 5.1." etc.
  // Group 1 captures the number (without trailing dot), group 2 captures any inline title text.
  private static final Pattern ARTICLE_HEADING =
      Pattern.compile("^Madd[əe]\\s+(\\d+[\\d\\-]*)\\.?\\s*(.*)$", Pattern.DOTALL);

  public List<ParsedArticle> parse(String html) {
    Document doc = Jsoup.parse(html);
    Elements paragraphs = doc.select("p, h1, h2, h3, h4, h5, h6, div.article");

    List<ParsedArticle> results = new ArrayList<>();
    String currentNumber = null;
    String currentTitle = null;
    StringBuilder currentBody = new StringBuilder();
    String currentParent = null;

    for (Element el : paragraphs) {
      String text = el.text().strip();
      if (text.isBlank()) continue;

      Matcher m = ARTICLE_HEADING.matcher(text);
      if (m.matches()) {
        if (currentNumber != null && !currentBody.isEmpty()) {
          results.add(
              new ParsedArticle(
                  currentNumber, currentTitle, currentBody.toString().strip(), currentParent));
        }
        currentNumber = m.group(1).strip();
        String rest = m.group(2).strip();
        // If the rest of the heading line is short, treat it as a title
        currentTitle = (!rest.isBlank() && rest.length() < 120) ? rest : null;
        currentBody = new StringBuilder();
        if (currentTitle == null && !rest.isBlank()) {
          currentBody.append(rest);
        }
      } else if (currentNumber != null) {
        if (!currentBody.isEmpty()) currentBody.append("\n");
        currentBody.append(text);
      }
    }

    // Flush last article
    if (currentNumber != null && !currentBody.isEmpty()) {
      results.add(
          new ParsedArticle(
              currentNumber, currentTitle, currentBody.toString().strip(), currentParent));
    }

    return results;
  }
}
