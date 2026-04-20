package az.legalqa.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class CorrelationIdFilterTest {

  MockMvc mockMvc;

  @RestController
  static class ProbeController {
    @GetMapping("/probe")
    void probe() {}
  }

  @BeforeEach
  void setup() {
    mockMvc =
        MockMvcBuilders.standaloneSetup(new ProbeController())
            .addFilters(new CorrelationIdFilter())
            .build();
  }

  @Test
  void generatesCorrelationIdWhenNotProvided() throws Exception {
    var result = mockMvc.perform(MockMvcRequestBuilders.get("/probe")).andReturn();

    String id = result.getResponse().getHeader(CorrelationIdFilter.HEADER);
    assertThat(id).isNotBlank();
  }

  @Test
  void echoesIncomingCorrelationId() throws Exception {
    var result =
        mockMvc
            .perform(
                MockMvcRequestBuilders.get("/probe")
                    .header(CorrelationIdFilter.HEADER, "my-trace-abc"))
            .andReturn();

    assertThat(result.getResponse().getHeader(CorrelationIdFilter.HEADER))
        .isEqualTo("my-trace-abc");
  }

  @Test
  void generatesDifferentIdPerRequest() throws Exception {
    var first =
        mockMvc
            .perform(MockMvcRequestBuilders.get("/probe"))
            .andReturn()
            .getResponse()
            .getHeader(CorrelationIdFilter.HEADER);

    var second =
        mockMvc
            .perform(MockMvcRequestBuilders.get("/probe"))
            .andReturn()
            .getResponse()
            .getHeader(CorrelationIdFilter.HEADER);

    assertThat(first).isNotEqualTo(second);
  }
}
