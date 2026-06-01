package com.fulfilment.application.monolith.warehouses.domain.exceptions;

/**
 * Raised when an operation targets a Business Unit Code that has no active warehouse.
 *
 * <p>Distinct from {@link IllegalArgumentException} (validation failure) so the REST adapter
 * can map "not found" to 404 and validation problems to 400 without inspecting message text.
 */
public class WarehouseNotFoundException extends RuntimeException {

  public WarehouseNotFoundException(String message) {
    super(message);
  }
}
