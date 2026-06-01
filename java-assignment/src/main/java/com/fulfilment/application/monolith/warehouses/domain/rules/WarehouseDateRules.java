package com.fulfilment.application.monolith.warehouses.domain.rules;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.time.LocalDateTime;

/**
 * Centralized business rules for date handling on Warehouses.
 *
 * This exists to avoid scattering date logic across use cases
 * and to make the invariants explicit and reviewable.
 */
public final class WarehouseDateRules {

  private WarehouseDateRules() {}

  /**
   * Validates that a new warehouse has correct date state.
   */
  public static void validateForCreation(Warehouse warehouse, LocalDateTime now) {
    if (warehouse.createdAt == null) {
      throw new IllegalArgumentException("createdAt must be set on creation");
    }
    if (warehouse.createdAt.isAfter(now.plusSeconds(5))) {
      throw new IllegalArgumentException("createdAt cannot be in the future");
    }
    if (warehouse.archivedAt != null) {
      throw new IllegalArgumentException("New warehouse cannot be created in archived state");
    }
  }

  /**
   * Validates that archival is allowed for the given warehouse at the given time.
   */
  public static void validateForArchival(Warehouse warehouse, LocalDateTime now) {
    if (warehouse.createdAt != null && now.isBefore(warehouse.createdAt)) {
      throw new IllegalArgumentException("archivedAt cannot be before createdAt");
    }
  }
}
