package com.fulfilment.application.monolith.warehouses.adapters.time;

import com.fulfilment.application.monolith.warehouses.domain.ports.TimeProvider;
import java.time.LocalDateTime;

/**
 * Test double for TimeProvider that returns a fixed point in time.
 * Extremely useful for deterministic testing of date-based business rules.
 */
public class FixedTimeProvider implements TimeProvider {

  private final LocalDateTime fixedTime;

  public FixedTimeProvider(LocalDateTime fixedTime) {
    this.fixedTime = fixedTime;
  }

  @Override
  public LocalDateTime now() {
    return fixedTime;
  }
}
