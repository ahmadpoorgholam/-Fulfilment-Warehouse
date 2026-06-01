package com.fulfilment.application.monolith.warehouses.domain.rules;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class WarehouseDateRulesTest {

    @Test
    void shouldAllowValidCreation() {
        Warehouse w = new Warehouse();
        w.businessUnitCode = "TEST.001";
        w.location = "ZWOLLE-001";
        w.capacity = 50;
        w.stock = 10;
        w.createdAt = LocalDateTime.of(2025, 1, 10, 12, 0);
        w.archivedAt = null;

        LocalDateTime now = LocalDateTime.of(2025, 1, 10, 12, 5);

        assertDoesNotThrow(() -> WarehouseDateRules.validateForCreation(w, now));
    }

    @Test
    void shouldRejectFutureCreatedAt() {
        Warehouse w = new Warehouse();
        w.createdAt = LocalDateTime.of(2025, 1, 10, 12, 10);
        w.archivedAt = null;

        LocalDateTime now = LocalDateTime.of(2025, 1, 10, 12, 0);

        assertThrows(IllegalArgumentException.class, () -> WarehouseDateRules.validateForCreation(w, now));
    }

    @Test
    void shouldRejectArchivedOnCreation() {
        Warehouse w = new Warehouse();
        w.createdAt = LocalDateTime.of(2025, 1, 10, 12, 0);
        w.archivedAt = LocalDateTime.of(2025, 1, 10, 12, 1);

        assertThrows(IllegalArgumentException.class,
                () -> WarehouseDateRules.validateForCreation(w, LocalDateTime.of(2025, 1, 10, 12, 2)));
    }

    @Test
    void shouldRejectArchiveBeforeCreation() {
        Warehouse w = new Warehouse();
        w.createdAt = LocalDateTime.of(2025, 1, 10, 12, 0);

        // Trying to archive at a time before the warehouse was created should fail
        assertThrows(IllegalArgumentException.class,
                () -> WarehouseDateRules.validateForArchival(w, LocalDateTime.of(2025, 1, 10, 11, 0)));
    }

    @Test
    void shouldAllowCreatedAtWithinFiveSecondClockSkew() {
        Warehouse w = new Warehouse();
        LocalDateTime now = LocalDateTime.of(2025, 1, 10, 12, 0, 0);
        w.createdAt = now.plusSeconds(5); // exactly at the tolerance boundary
        w.archivedAt = null;

        assertDoesNotThrow(() -> WarehouseDateRules.validateForCreation(w, now));
    }

    @Test
    void shouldRejectCreatedAtBeyondFiveSecondClockSkew() {
        Warehouse w = new Warehouse();
        LocalDateTime now = LocalDateTime.of(2025, 1, 10, 12, 0, 0);
        w.createdAt = now.plusSeconds(6); // just past the tolerance
        w.archivedAt = null;

        assertThrows(IllegalArgumentException.class,
                () -> WarehouseDateRules.validateForCreation(w, now));
    }

    @Test
    void shouldAllowArchiveAtExactlyCreatedAt() {
        Warehouse w = new Warehouse();
        LocalDateTime created = LocalDateTime.of(2025, 1, 10, 12, 0);
        w.createdAt = created;

        assertDoesNotThrow(() -> WarehouseDateRules.validateForArchival(w, created));
    }

    @Test
    void shouldAllowArchiveWhenCreatedAtIsNull() {
        Warehouse w = new Warehouse(); // no createdAt -> no lower bound to enforce

        assertDoesNotThrow(() -> WarehouseDateRules.validateForArchival(w, LocalDateTime.now()));
    }
}
