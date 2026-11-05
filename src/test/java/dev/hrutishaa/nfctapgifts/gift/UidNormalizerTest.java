package dev.hrutishaa.nfctapgifts.gift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class UidNormalizerTest {

    @Test
    void stripsSeparatorsAndUppercases() {
        assertEquals("04A1B2C3D4E5F6", UidNormalizer.normalize("04:a1:b2:c3:d4:e5:f6"));
        assertEquals("04A1B2C3D4E5F6", UidNormalizer.normalize("04-A1-B2-C3-D4-E5-F6"));
        assertEquals("04A1B2C3D4E5F6", UidNormalizer.normalize("04 A1 B2 C3 D4 E5 F6"));
    }

    @Test
    void rejectsOddLengthShortOrNonHex() {
        assertThrows(GiftException.class, () -> UidNormalizer.normalize("04A1B2C"));
        assertThrows(GiftException.class, () -> UidNormalizer.normalize("04A1B2"));
        assertThrows(GiftException.class, () -> UidNormalizer.normalize("04GG"));
        assertThrows(GiftException.class, () -> UidNormalizer.normalize("  "));
        assertThrows(GiftException.class, () -> UidNormalizer.normalize(null));
    }
}
