package dev.hrutishaa.nfctapgifts.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AppPropertiesTest {

    @Test
    void normalizesThePublicUrlAndBlankToken() {
        AppProperties properties = new AppProperties("http://localhost:8080/", "  ", 0, false, 0);
        assertEquals("http://localhost:8080", properties.publicBaseUrl());
        assertNull(properties.adminToken());
        assertEquals(8, properties.codeLength());
        assertEquals(10, properties.bcryptStrength());
    }

    @Test
    void rejectsANonHttpBaseUrl() {
        assertThrows(IllegalArgumentException.class, () -> new AppProperties("ftp://example.com", null, 8, false, 10));
    }
}
