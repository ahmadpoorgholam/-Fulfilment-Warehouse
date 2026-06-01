package com.fulfilment.application.monolith.warehouses.domain.ports;

import java.time.LocalDateTime;

/**
 * Abstraction over the system clock.
 *
 * Primary purpose: Make code that depends on "current time" (especially date validation
 * and timestamping) fully testable without relying on LocalDateTime.now() directly.
 *
 * This is a common senior-level technique to avoid one of the most frequent
 * AI-generated code weaknesses: non-deterministic time handling.
 */
public interface TimeProvider {

  /**
   * Returns the current time according to this provider.
   */
  LocalDateTime now();
}
