package az.legalqa.lib;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class UuidV7 {

  private UuidV7() {}

  public static UUID generate() {
    long ts = System.currentTimeMillis();
    long rand = ThreadLocalRandom.current().nextLong();
    long msb = (ts << 16) | 0x7000L | ((rand >>> 52) & 0x0FFFL);
    long lsb =
        0x8000_0000_0000_0000L | (ThreadLocalRandom.current().nextLong() & 0x3FFF_FFFF_FFFF_FFFFL);
    return new UUID(msb, lsb);
  }
}
