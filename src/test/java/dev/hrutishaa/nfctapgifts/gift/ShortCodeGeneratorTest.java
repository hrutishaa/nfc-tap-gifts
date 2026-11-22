package dev.hrutishaa.nfctapgifts.gift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShortCodeGeneratorTest {

    @Test
    void usesTheUnambiguousAlphabet() {
        ShortCodeGenerator generator = new ShortCodeGenerator();
        String first = generator.next(8);
        String second = generator.next(8);
        assertEquals(8, first.length());
        assertNotEquals(first, second);
        assertTrue(first.chars().allMatch(ch -> ShortCodeGenerator.ALPHABET.indexOf(ch) >= 0));
        assertTrue(second.chars().allMatch(ch -> ShortCodeGenerator.ALPHABET.indexOf(ch) >= 0));
    }
}
