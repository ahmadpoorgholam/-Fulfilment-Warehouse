package com.fulfilment.application.monolith.stores;

import jakarta.enterprise.context.ApplicationScoped;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jboss.logging.Logger;

/**
 * Emulates integration with a legacy store management system.
 * In a real system this would call an external service or message queue.
 *
 * Current implementation writes to a temp file purely for demonstration.
 * Debug logging is intentionally minimal to avoid polluting test output.
 */
@ApplicationScoped
public class LegacyStoreManagerGateway {

  private static final Logger LOGGER = Logger.getLogger(LegacyStoreManagerGateway.class);

  public void createStoreOnLegacySystem(Store store) {
    writeToFile(store);
  }

  public void updateStoreOnLegacySystem(Store store) {
    writeToFile(store);
  }

  public void deleteStoreOnLegacySystem(Store store) {
    writeToFile(store);
  }

  private void writeToFile(Store store) {
    try {
      Path tempFile = Files.createTempFile(store.name, ".txt");

      String content = String.format(
          "Store sync [name=%s, stock=%d]",
          store.name,
          store.quantityProductsInStock
      );

      Files.write(tempFile, content.getBytes());
      LOGGER.debugf("Legacy sync written to temp file: %s", tempFile);

      // Clean up immediately (demo only)
      Files.delete(tempFile);

    } catch (Exception e) {
      LOGGER.error("Failed to simulate legacy store sync", e);
    }
  }
}
