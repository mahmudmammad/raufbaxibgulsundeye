package az.legalqa;

import az.legalqa.config.AnthropicProperties;
import az.legalqa.config.CohereProperties;
import java.util.concurrent.Executors;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.embedded.tomcat.TomcatProtocolHandlerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({CohereProperties.class, AnthropicProperties.class})
public class LegalQaApplication {

  public static void main(String[] args) {
    SpringApplication.run(LegalQaApplication.class, args);
  }

  @Bean
  public TomcatProtocolHandlerCustomizer<?> virtualThreadExecutor() {
    return handler -> handler.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
  }
}
