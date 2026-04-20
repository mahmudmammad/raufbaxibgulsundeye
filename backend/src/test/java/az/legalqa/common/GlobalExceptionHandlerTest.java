package az.legalqa.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

  MockMvc mockMvc;

  @RestController
  @RequestMapping("/test")
  static class TestController {
    record Input(@NotBlank String value) {}

    @PostMapping
    String echo(@RequestBody @Valid Input input) {
      return input.value();
    }
  }

  @BeforeEach
  void setup() {
    mockMvc =
        MockMvcBuilders.standaloneSetup(new TestController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .addFilters(new CorrelationIdFilter())
            .build();
  }

  @Test
  void returns400WithFieldErrorsOnValidationFailure() throws Exception {
    mockMvc
        .perform(post("/test").contentType(MediaType.APPLICATION_JSON).content("{\"value\": \"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.message").value("value: must not be blank"))
        .andExpect(jsonPath("$.timestamp").isNotEmpty());
  }

  @Test
  void errorResponseIncludesCorrelationId() throws Exception {
    var result =
        mockMvc
            .perform(
                post("/test")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"value\": \"\"}")
                    .header(CorrelationIdFilter.HEADER, "trace-xyz"))
            .andExpect(status().isBadRequest())
            .andReturn();

    assertThat(result.getResponse().getContentAsString()).contains("trace-xyz");
  }
}
