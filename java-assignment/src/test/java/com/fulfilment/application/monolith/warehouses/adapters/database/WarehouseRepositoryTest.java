package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * Persistence-invariant tests for the {@link WarehouseRepository} adapter.
 *
 * <p>{@link TestTransaction} wraps each test in a transaction that is rolled back afterwards, so
 * tests are deterministic and never leak state into one another or the shared seed data.
 */
@QuarkusTest
class WarehouseRepositoryTest {

  @Inject WarehouseRepository repository;

  private static final LocalDateTime CREATED = LocalDateTime.of(2024, 1, 1, 0, 0);

  @Test
  @TestTransaction
  void getAllAndFindByBusinessUnitCodeExcludeArchived() {
    repository.create(warehouse("TST.ACTIVE", "AMSTERDAM-002", 10, 1, CREATED, null));
    repository.create(warehouse("TST.ARCHIVED", "AMSTERDAM-002", 10, 1, CREATED, CREATED.plusDays(1)));

    boolean activeVisible =
        repository.getAll().stream().anyMatch(w -> "TST.ACTIVE".equals(w.businessUnitCode));
    boolean archivedVisible =
        repository.getAll().stream().anyMatch(w -> "TST.ARCHIVED".equals(w.businessUnitCode));

    assertTrue(activeVisible, "active warehouse must be returned by getAll");
    assertFalse(archivedVisible, "archived warehouse must be hidden from getAll");

    assertNotNull(repository.findByBusinessUnitCode("TST.ACTIVE"));
    assertNull(repository.findByBusinessUnitCode("TST.ARCHIVED"),
        "findByBusinessUnitCode must only resolve active warehouses");
  }

  @Test
  @TestTransaction
  void updatePreservesCreatedAt() {
    repository.create(warehouse("TST.UPD", "EINDHOVEN-001", 20, 2, CREATED, null));

    Warehouse change = warehouse("TST.UPD", "EINDHOVEN-001", 35, 9, LocalDateTime.of(2099, 1, 1, 0, 0), null);
    repository.update(change);

    Warehouse reloaded = repository.findByBusinessUnitCode("TST.UPD");
    assertNotNull(reloaded);
    assertEquals(CREATED, reloaded.createdAt, "createdAt must survive an update unchanged");
    assertEquals(35, reloaded.capacity);
    assertEquals(9, reloaded.stock);
  }

  @Test
  @TestTransaction
  void archivingViaUpdateRemovesItFromActiveQueries() {
    repository.create(warehouse("TST.ARCH", "HELMOND-001", 15, 3, CREATED, null));
    assertNotNull(repository.findByBusinessUnitCode("TST.ARCH"));

    Warehouse toArchive = repository.findByBusinessUnitCode("TST.ARCH");
    toArchive.archivedAt = CREATED.plusDays(2);
    repository.update(toArchive);

    assertNull(repository.findByBusinessUnitCode("TST.ARCH"),
        "an archived warehouse must no longer be resolvable as active");
  }

  private static Warehouse warehouse(
      String buc, String location, int capacity, int stock, LocalDateTime createdAt, LocalDateTime archivedAt) {
    Warehouse w = new Warehouse();
    w.businessUnitCode = buc;
    w.location = location;
    w.capacity = capacity;
    w.stock = stock;
    w.createdAt = createdAt;
    w.archivedAt = archivedAt;
    return w;
  }
}
