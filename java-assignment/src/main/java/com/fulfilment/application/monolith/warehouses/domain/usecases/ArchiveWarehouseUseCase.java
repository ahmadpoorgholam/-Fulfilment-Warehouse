package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.TimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import com.fulfilment.application.monolith.warehouses.domain.rules.WarehouseDateRules;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;

@ApplicationScoped
public class ArchiveWarehouseUseCase implements ArchiveWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final TimeProvider timeProvider;

  @Inject
  public ArchiveWarehouseUseCase(WarehouseStore warehouseStore, TimeProvider timeProvider) {
    this.warehouseStore = warehouseStore;
    this.timeProvider = timeProvider;
  }

  @Override
  @Transactional
  public void archive(Warehouse warehouse) {
    if (warehouse == null || warehouse.businessUnitCode == null) {
      throw new IllegalArgumentException("Warehouse with businessUnitCode is required for archive");
    }

    // Re-resolve the current active record (in case caller passed a stale copy)
    Warehouse current = warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode);
    if (current == null) {
      throw new WarehouseNotFoundException("Warehouse not found or already archived: " + warehouse.businessUnitCode);
    }

    LocalDateTime now = timeProvider.now();

    WarehouseDateRules.validateForArchival(current, now);

    current.archivedAt = now;
    warehouseStore.update(current);
  }
}
