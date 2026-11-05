package dev.hrutishaa.nfctapgifts.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.hrutishaa.nfctapgifts.gift.GiftException;
import org.junit.jupiter.api.Test;

class AdminTokenGuardTest {

    @Test
    void allowsEveryoneWhenUnset() {
        AdminTokenGuard guard = new AdminTokenGuard(new AppProperties("http://localhost:8080", null, 8, false, 4));
        assertDoesNotThrow(() -> guard.check(null));
    }

    @Test
    void requiresTheConfiguredToken() {
        AdminTokenGuard guard = new AdminTokenGuard(new AppProperties("http://localhost:8080", "test-token", 8, false, 4));
        assertThrows(GiftException.class, () -> guard.check("nope"));
        assertDoesNotThrow(() -> guard.check("test-token"));
    }
}
