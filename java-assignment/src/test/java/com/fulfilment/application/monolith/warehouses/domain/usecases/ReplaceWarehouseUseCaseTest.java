package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.adapters.time.FixedTimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReplaceWarehouseUseCaseTest {

  @Mock private WarehouseStore warehouseStore;
  @Mock private ArchiveWarehouseOperation archiveOp;
  @Mock private CreateWarehouseOperation createOp;

  private ReplaceWarehouseUseCase useCase;

  @BeforeEach
  void setUp() {
    var timeProvider = new FixedTimeProvider(LocalDateTime.of(2025, 1, 15, 10, 0));
    useCase = new ReplaceWarehouseUseCase(warehouseStore, archiveOp, createOp, timeProvider);
  }

  @Test
  void shouldReplaceArchivingBeforeCreatingAndReusingBusinessUnitCode() {
    Warehouse old = createActive("MWH.R01", "ZWOLLE-001", 100, 25);
    Warehouse replacement = createReplacement("MWH.R01", "ZWOLLE-002", 60, 25); // same stock, higher cap

    when(warehouseStore.findByBusinessUnitCode("MWH.R01")).thenReturn(old);

    ArgumentCaptor<Warehouse> createCaptor = ArgumentCaptor.forClass(Warehouse.class);

    useCase.replace(replacement);

    // The old warehouse must be archived BEFORE the replacement is created (frees capacity/count).
    InOrder inOrder = inOrder(archiveOp, createOp);
    inOrder.verify(archiveOp).archive(old);
    inOrder.verify(createOp).create(createCaptor.capture());

    // The replacement must reuse the old Business Unit Code.
    assertEquals("MWH.R01", createCaptor.getValue().businessUnitCode);
  }

  @Test
  void shouldRejectWhenStockDoesNotMatch() {
    Warehouse old = createActive("MWH.R02", "AMSTERDAM-001", 80, 15);
    Warehouse replacement = createReplacement("MWH.R02", "AMSTERDAM-001", 50, 20); // wrong stock

    when(warehouseStore.findByBusinessUnitCode("MWH.R02")).thenReturn(old);

    assertThrows(IllegalArgumentException.class, () -> useCase.replace(replacement));
    verify(archiveOp, never()).archive(any());
    verify(createOp, never()).create(any());
  }

  @Test
  void shouldRejectWhenNewCapacityCannotAccommodateStock() {
    Warehouse old = createActive("MWH.R03", "TILBURG-001", 40, 30);
    Warehouse replacement = createReplacement("MWH.R03", "TILBURG-001", 25, 30); // cap 25 < stock 30

    when(warehouseStore.findByBusinessUnitCode("MWH.R03")).thenReturn(old);

    assertThrows(IllegalArgumentException.class, () -> useCase.replace(replacement));
    verify(archiveOp, never()).archive(any());
    verify(createOp, never()).create(any());
  }

  @Test
  void shouldThrowNotFoundWhenOriginalWarehouseDoesNotExist() {
    Warehouse replacement = createReplacement("MISSING", "SOMEWHERE", 100, 10);
    when(warehouseStore.findByBusinessUnitCode("MISSING")).thenReturn(null);

    assertThrows(WarehouseNotFoundException.class, () -> useCase.replace(replacement));
    verify(archiveOp, never()).archive(any());
    verify(createOp, never()).create(any());
  }

  @Test
  void shouldRejectMissingBusinessUnitCode() {
    Warehouse replacement = createReplacement("  ", "SOMEWHERE", 100, 10);

    assertThrows(IllegalArgumentException.class, () -> useCase.replace(replacement));
    verify(archiveOp, never()).archive(any());
    verify(createOp, never()).create(any());
  }

  @Test
  void shouldAllowWhenNewCapacityExactlyEqualsStock() {
    Warehouse old = createActive("MWH.R04", "HELMOND-001", 40, 30);
    Warehouse replacement = createReplacement("MWH.R04", "HELMOND-001", 30, 30); // cap == stock

    when(warehouseStore.findByBusinessUnitCode("MWH.R04")).thenReturn(old);

    useCase.replace(replacement);

    verify(archiveOp).archive(old);
    verify(createOp).create(any(Warehouse.class));
  }

  private Warehouse createActive(String buc, String loc, int cap, int stock) {
    Warehouse w = new Warehouse();
    w.businessUnitCode = buc;
    w.location = loc;
    w.capacity = cap;
    w.stock = stock;
    w.archivedAt = null;
    return w;
  }

  private Warehouse createReplacement(String buc, String newLoc, int newCap, int stock) {
    Warehouse w = new Warehouse();
    w.businessUnitCode = buc;
    w.location = newLoc;
    w.capacity = newCap;
    w.stock = stock;
    return w;
  }
}
