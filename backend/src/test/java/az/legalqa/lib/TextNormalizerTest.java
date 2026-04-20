package az.legalqa.lib;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextNormalizerTest {

  @Test
  void stripsLeadingAndTrailingWhitespace() {
    assertThat(TextNormalizer.normalize("  hello  ")).isEqualTo("hello");
  }

  @Test
  void collapsesInternalWhitespace() {
    assertThat(TextNormalizer.normalize("hello   world")).isEqualTo("hello world");
  }

  @Test
  void sha256IsStableForSameInput() {
    String a = TextNormalizer.sha256("İşçinin hüquqları");
    String b = TextNormalizer.sha256("İşçinin hüquqları");
    assertThat(a).isEqualTo(b);
  }

  @Test
  void sha256DiffersForDifferentInput() {
    assertThat(TextNormalizer.sha256("text one")).isNotEqualTo(TextNormalizer.sha256("text two"));
  }

  @Test
  void sha256IsInsensitiveToTrailingWhitespace() {
    assertThat(TextNormalizer.sha256("İşçi ")).isEqualTo(TextNormalizer.sha256("İşçi"));
  }

  @Test
  void sha256Is64HexChars() {
    assertThat(TextNormalizer.sha256("test")).hasSize(64);
  }
}
