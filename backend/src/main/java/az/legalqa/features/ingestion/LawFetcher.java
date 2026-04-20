package az.legalqa.features.ingestion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
class LawFetcher {

  private static final Logger log = LoggerFactory.getLogger(LawFetcher.class);
  private static final Pattern EQANUN_SPA =
      Pattern.compile("https://e-qanun\\.az/framework/(\\d+)");

  private final RestClient webClient;

  LawFetcher(RestClient webRestClient) {
    this.webClient = webRestClient;
  }

  String fetch(String url) {
    log.info("Fetching law HTML from {}", url);
    Matcher m = EQANUN_SPA.matcher(url);
    if (m.matches()) {
      return fetchEqanun(m.group(1));
    }
    return webClient.get().uri(url).retrieve().body(String.class);
  }

  // e-qanun.az is a React SPA. The actual HTML lives at a separate URL returned by their API.
  // That HTML file also requires a Referer header or the CDN returns 403.
  private String fetchEqanun(String id) {
    String apiUrl = "https://api.e-qanun.az/framework/" + id;
    log.info("Resolving e-qanun.az HTML URL via API: {}", apiUrl);

    EqanunApiResponse meta = webClient.get().uri(apiUrl).retrieve().body(EqanunApiResponse.class);

    if (meta == null || meta.data() == null || meta.data().htmlUrl() == null) {
      throw new IllegalStateException("No htmlUrl in e-qanun.az API response for id=" + id);
    }

    String htmlUrl = meta.data().htmlUrl();
    log.info("Fetching HTML file: {}", htmlUrl);
    return webClient
        .get()
        .uri(htmlUrl)
        .header("Referer", "https://e-qanun.az/")
        .retrieve()
        .body(String.class);
  }

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record EqanunApiResponse(EqanunData data) {}

  @JsonIgnoreProperties(ignoreUnknown = true)
  private record EqanunData(String htmlUrl) {}
}
