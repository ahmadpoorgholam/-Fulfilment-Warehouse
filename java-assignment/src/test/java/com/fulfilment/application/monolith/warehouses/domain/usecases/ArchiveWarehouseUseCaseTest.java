package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.adapters.time.FixedTimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ArchiveWarehouseUseCaseTest {

  @Mock private WarehouseStore warehouseStore;

  private ArchiveWarehouseUseCase useCase;

  private static final LocalDateTime FIXED = LocalDateTime.of(2025, 1, 15, 10, 0);

  @BeforeEach
  void setUp() {
    useCase = new ArchiveWarehouseUseCase(warehouseStore, new FixedTimeProvider(FIXED));
  }

  @Test
  void shouldArchiveStampingArchivedAtAndPreservingCreatedAt() {
    LocalDateTime created = LocalDateTime.of(2024, 7, 1, 0, 0);
    Warehouse existing = createActive("MWH.010", "AMSTERDAM-001", 50);
    existing.createdAt = created;
    when(warehouseStore.findByBusinessUnitCode("MWH.010")).thenReturn(existing);

    ArgumentCaptor<Warehouse> captor = ArgumentCaptor.forClass(Warehouse.class);

    useCase.archive(existing);

    verify(warehouseStore).update(captor.capture());
    Warehouse updated = captor.getValue();
    assertEquals(FIXED, updated.archivedAt, "archivedAt must be stamped from the TimeProvider");
    assertEquals(created, updated.createdAt, "createdAt must be preserved on archive");
  }

  @Test
  void shouldThrowNotFoundWhenWarehouseNotFound() {
    Warehouse toArchive = createActive("NONEXIST", "SOME-LOC", 10);
    when(warehouseStore.findByBusinessUnitCode("NONEXIST")).thenReturn(null);

    assertThrows(WarehouseNotFoundException.class, () -> useCase.archive(toArchive));
    verify(warehouseStore, never()).update(any());
  }

  @Test
  void shouldRejectWhenBusinessUnitCodeIsNull() {
    Warehouse bad = new Warehouse();
    assertThrows(IllegalArgumentException.class, () -> useCase.archive(bad));
    verify(warehouseStore, never()).update(any());
  }

  @Test
  void shouldAllowArchiveWhenNowEqualsCreatedAt() {
    Warehouse existing = createActive("MWH.011", "AMSTERDAM-001", 50);
    existing.createdAt = FIXED; // archival at exactly createdAt is allowed (not before)
    when(warehouseStore.findByBusinessUnitCode("MWH.011")).thenReturn(existing);

    useCase.archive(existing);

    verify(warehouseStore).update(any(Warehouse.class));
  }

  private Warehouse createActive(String buc, String loc, int cap) {
    Warehouse w = new Warehouse();
    w.businessUnitCode = buc;
    w.location = loc;
    w.capacity = cap;
    w.stock = 5;
    w.archivedAt = null;
    return w;
  }
}
