package az.legalqa.lib;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;

public final class TextNormalizer {

  private TextNormalizer() {}

  /** Trim, NFC-normalize, collapse internal whitespace. */
  public static String normalize(String text) {
    return Normalizer.normalize(text.strip(), Normalizer.Form.NFC).replaceAll("\\s+", " ");
  }

  /** SHA-256 of the normalized text. Stable across ingestion runs for unchanged articles. */
  public static String sha256(String text) {
    try {
      byte[] hash =
          MessageDigest.getInstance("SHA-256")
              .digest(normalize(text).getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(hash);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 not available", e);
    }
  }
}
