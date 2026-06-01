package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.TimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import com.fulfilment.application.monolith.warehouses.domain.rules.WarehouseDateRules;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;
  private final TimeProvider timeProvider;

  @Inject
  public CreateWarehouseUseCase(WarehouseStore warehouseStore,
                                LocationResolver locationResolver,
                                TimeProvider timeProvider) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
    this.timeProvider = timeProvider;
  }

  @Override
  @Transactional
  public void create(Warehouse warehouse) {
    if (warehouse.businessUnitCode == null || warehouse.businessUnitCode.isBlank()) {
      throw new IllegalArgumentException("Business unit code is required");
    }

    // Business Unit Code Verification: must not already exist (active)
    if (warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode) != null) {
      throw new IllegalArgumentException("Business unit code already exists: " + warehouse.businessUnitCode);
    }

    // Location Validation
    Location loc = locationResolver.resolveByIdentifier(warehouse.location);
    if (loc == null) {
      throw new IllegalArgumentException("Invalid or unknown location: " + warehouse.location);
    }

    int newCap = (warehouse.capacity != null) ? warehouse.capacity : 0;
    int newStock = (warehouse.stock != null) ? warehouse.stock : 0;

    // Capacity and Stock Validation: stock must not exceed own capacity
    if (newStock > newCap) {
      throw new IllegalArgumentException("Stock cannot exceed warehouse capacity");
    }

    // Warehouse Creation Feasibility: max number of warehouses at location
    long currentCount = warehouseStore.getAll().stream()
        .filter(w -> w.location != null && w.location.equals(warehouse.location))
        .count();
    if (currentCount >= loc.maxNumberOfWarehouses) {
      throw new IllegalArgumentException("Maximum number of warehouses reached for location: " + warehouse.location);
    }

    // Capacity Feasibility: sum of capacities at location + new must not exceed location max
    int currentCapSum = warehouseStore.getAll().stream()
        .filter(w -> w.location != null && w.location.equals(warehouse.location))
        .mapToInt(w -> (w.capacity != null) ? w.capacity : 0)
        .sum();
    if (currentCapSum + newCap > loc.maxCapacity) {
      throw new IllegalArgumentException("Location maximum capacity would be exceeded");
    }

    // Date handling with validation (using injected TimeProvider for testability)
    LocalDateTime now = timeProvider.now();
    warehouse.createdAt = now;
    warehouse.archivedAt = null;

    WarehouseDateRules.validateForCreation(warehouse, now);

    warehouseStore.create(warehouse);
  }
}
