package com.fulfilment.application.monolith.warehouses.adapters.time;

import com.fulfilment.application.monolith.warehouses.domain.ports.TimeProvider;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDateTime;

/**
 * Default production implementation of TimeProvider.
 * Simply delegates to LocalDateTime.now().
 */
@ApplicationScoped
public class SystemTimeProvider implements TimeProvider {

  @Override
  public LocalDateTime now() {
    return LocalDateTime.now();
  }
}
