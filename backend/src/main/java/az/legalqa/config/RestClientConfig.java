package az.legalqa.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
class RestClientConfig {

  @Bean
  RestClient cohereRestClient(
      CohereProperties props,
      @org.springframework.beans.factory.annotation.Value(
              "${cohere.base-url:https://api.cohere.com/v2}")
          String baseUrl) {
    return RestClient.builder()
        .baseUrl(baseUrl)
        .requestFactory(jdkFactory(props.timeoutSeconds()))
        .defaultHeader("Authorization", "Bearer " + props.apiKey())
        .defaultHeader("Content-Type", "application/json")
        .build();
  }

  @Bean
  RestClient anthropicRestClient(AnthropicProperties props) {
    return RestClient.builder()
        .baseUrl("https://api.anthropic.com/v1")
        .requestFactory(jdkFactory(props.timeoutSeconds()))
        .defaultHeader("x-api-key", props.apiKey())
        .defaultHeader("anthropic-version", "2023-06-01")
        .defaultHeader("Content-Type", "application/json")
        .build();
  }

  @Bean
  RestClient webRestClient() {
    return RestClient.builder()
        .requestFactory(jdkFactory(30))
        .defaultHeader("User-Agent", "LegalQA-Ingestion-Bot/1.0")
        .build();
  }

  private JdkClientHttpRequestFactory jdkFactory(int timeoutSeconds) {
    var httpClient =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .version(HttpClient.Version.HTTP_1_1)
            .build();
    var factory = new JdkClientHttpRequestFactory(httpClient);
    factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
    return factory;
  }
}
