package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.adapters.time.FixedTimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateWarehouseUseCaseTest {

  @Mock private WarehouseStore warehouseStore;
  @Mock private LocationResolver locationResolver;

  private CreateWarehouseUseCase useCase;

  private static final LocalDateTime FIXED = LocalDateTime.of(2025, 1, 15, 10, 0);

  // maxNumberOfWarehouses = 2, maxCapacity = 100
  private final Location validLocation = new Location("ZWOLLE-002", 2, 100);

  @BeforeEach
  void setUp() {
    useCase = new CreateWarehouseUseCase(warehouseStore, locationResolver, new FixedTimeProvider(FIXED));
  }

  @Test
  void shouldCreateWarehouseAndStampDatesWhenAllValidationsPass() {
    Warehouse newWh = createWarehouse("NEW.001", "ZWOLLE-002", 30, 10);

    when(warehouseStore.findByBusinessUnitCode("NEW.001")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);
    when(warehouseStore.getAll()).thenReturn(Collections.emptyList());

    ArgumentCaptor<Warehouse> captor = ArgumentCaptor.forClass(Warehouse.class);

    useCase.create(newWh);

    verify(warehouseStore).create(captor.capture());
    Warehouse persisted = captor.getValue();
    assertEquals("NEW.001", persisted.businessUnitCode);
    assertEquals("ZWOLLE-002", persisted.location);
    assertEquals(30, persisted.capacity);
    assertEquals(10, persisted.stock);
    assertEquals(FIXED, persisted.createdAt, "createdAt must be stamped from the TimeProvider");
    assertNull(persisted.archivedAt, "a freshly created warehouse must not be archived");
  }

  @Test
  void shouldRejectWhenBusinessUnitCodeAlreadyExists() {
    Warehouse newWh = createWarehouse("MWH.001", "ZWOLLE-002", 30, 10);
    when(warehouseStore.findByBusinessUnitCode("MWH.001"))
        .thenReturn(createWarehouse("MWH.001", "ZWOLLE-002", 100, 10));

    assertThrows(IllegalArgumentException.class, () -> useCase.create(newWh));
    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldRejectWhenLocationIsUnknown() {
    Warehouse newWh = createWarehouse("NEW.002", "UNKNOWN-LOC", 30, 10);

    when(warehouseStore.findByBusinessUnitCode("NEW.002")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("UNKNOWN-LOC")).thenReturn(null);

    assertThrows(IllegalArgumentException.class, () -> useCase.create(newWh));
    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldRejectWhenMaxWarehousesAtLocationReached() {
    Warehouse newWh = createWarehouse("NEW.003", "ZWOLLE-002", 30, 10);

    when(warehouseStore.findByBusinessUnitCode("NEW.003")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);
    // Already at max (2)
    when(warehouseStore.getAll())
        .thenReturn(
            List.of(
                createActiveWarehouse("EXIST1", "ZWOLLE-002", 10),
                createActiveWarehouse("EXIST2", "ZWOLLE-002", 10)));

    assertThrows(IllegalArgumentException.class, () -> useCase.create(newWh));
    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldRejectWhenLocationCapacityWouldBeExceeded() {
    Warehouse newWh = createWarehouse("NEW.004", "ZWOLLE-002", 80, 10);

    when(warehouseStore.findByBusinessUnitCode("NEW.004")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);
    when(warehouseStore.getAll())
        .thenReturn(List.of(createActiveWarehouse("EXIST1", "ZWOLLE-002", 40))); // 40 + 80 > 100

    assertThrows(IllegalArgumentException.class, () -> useCase.create(newWh));
    verify(warehouseStore, never()).create(any());
  }

  @Test
  void shouldRejectWhenStockExceedsCapacity() {
    Warehouse newWh = createWarehouse("NEW.005", "ZWOLLE-002", 30, 50); // stock 50 > cap 30

    when(warehouseStore.findByBusinessUnitCode("NEW.005")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);

    assertThrows(IllegalArgumentException.class, () -> useCase.create(newWh));
    verify(warehouseStore, never()).create(any());
  }

  // --- boundary cases ---------------------------------------------------------------------

  @Test
  void shouldAllowWhenLocationCapacitySumExactlyEqualsMax() {
    Warehouse newWh = createWarehouse("NEW.006", "ZWOLLE-002", 60, 10);

    when(warehouseStore.findByBusinessUnitCode("NEW.006")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);
    when(warehouseStore.getAll())
        .thenReturn(List.of(createActiveWarehouse("EXIST1", "ZWOLLE-002", 40))); // 40 + 60 == 100

    useCase.create(newWh);

    verify(warehouseStore).create(any(Warehouse.class));
  }

  @Test
  void shouldAllowWhenStockExactlyEqualsCapacity() {
    Warehouse newWh = createWarehouse("NEW.007", "ZWOLLE-002", 30, 30); // stock == cap

    when(warehouseStore.findByBusinessUnitCode("NEW.007")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);
    when(warehouseStore.getAll()).thenReturn(Collections.emptyList());

    useCase.create(newWh);

    verify(warehouseStore).create(any(Warehouse.class));
  }

  @Test
  void shouldTreatNullCapacityAndStockAsZero() {
    Warehouse newWh = new Warehouse();
    newWh.businessUnitCode = "NEW.008";
    newWh.location = "ZWOLLE-002";
    // capacity and stock left null

    when(warehouseStore.findByBusinessUnitCode("NEW.008")).thenReturn(null);
    when(locationResolver.resolveByIdentifier("ZWOLLE-002")).thenReturn(validLocation);
    when(warehouseStore.getAll()).thenReturn(Collections.emptyList());

    useCase.create(newWh); // 0 stock <= 0 cap, 0 sum <= max -> allowed

    verify(warehouseStore).create(any(Warehouse.class));
  }

  @Test
  void shouldRejectBlankBusinessUnitCode() {
    Warehouse newWh = createWarehouse("   ", "ZWOLLE-002", 30, 10);

    assertThrows(IllegalArgumentException.class, () -> useCase.create(newWh));
    verify(warehouseStore, never()).create(any());
  }

  private Warehouse createWarehouse(String buc, String loc, int cap, int stock) {
    Warehouse w = new Warehouse();
    w.businessUnitCode = buc;
    w.location = loc;
    w.capacity = cap;
    w.stock = stock;
    return w;
  }

  private Warehouse createActiveWarehouse(String buc, String loc, int cap) {
    Warehouse w = createWarehouse(buc, loc, cap, 5);
    w.archivedAt = null;
    return w;
  }
}
