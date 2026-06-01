package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.TimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.Objects;

/**
 * Handles the "Replace Warehouse" business operation.
 *
 * <p>This is the most complex use case in the domain. It must be atomic:
 * the old warehouse is archived and the new one is created under the same
 * Business Unit Code, all within one database transaction.
 *
 * <p>Atomicity is achieved by:
 * <ul>
 *   <li>@Transactional on this method</li>
 *   <li>Delegation to Archive + Create operations (which also participate in the same tx)</li>
 * </ul>
 *
 * The design deliberately reuses the existing Create and Archive logic
 * after the replace-specific validations (stock match + capacity accommodation).
 */
@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final ArchiveWarehouseOperation archiveOperation;
  private final CreateWarehouseOperation createOperation;
  private final TimeProvider timeProvider;

  @Inject
  public ReplaceWarehouseUseCase(
      WarehouseStore warehouseStore,
      ArchiveWarehouseOperation archiveOperation,
      CreateWarehouseOperation createOperation,
      TimeProvider timeProvider) {
    this.warehouseStore = warehouseStore;
    this.archiveOperation = archiveOperation;
    this.createOperation = createOperation;
    this.timeProvider = timeProvider;
  }

  @Override
  @Transactional
  public void replace(Warehouse newWarehouse) {
    if (newWarehouse == null || newWarehouse.businessUnitCode == null || newWarehouse.businessUnitCode.isBlank()) {
      throw new IllegalArgumentException("Business unit code is required for replacement");
    }

    Warehouse old = warehouseStore.findByBusinessUnitCode(newWarehouse.businessUnitCode);
    if (old == null) {
      throw new WarehouseNotFoundException("Warehouse not found for business unit code: " + newWarehouse.businessUnitCode);
    }

    int oldStock = (old.stock != null) ? old.stock : 0;
    int newStock = (newWarehouse.stock != null) ? newWarehouse.stock : 0;
    int newCap = (newWarehouse.capacity != null) ? newWarehouse.capacity : 0;

    // Stock Matching (required for replace)
    if (!Objects.equals(newStock, oldStock)) {
      throw new IllegalArgumentException("Stock of the replacement warehouse must match the stock of the warehouse being replaced");
    }

    // Capacity Accommodation: new warehouse must be able to hold the (old) stock
    if (newCap < oldStock) {
      throw new IllegalArgumentException("Replacement warehouse capacity cannot accommodate existing stock");
    }

    // === ATOMIC REPLACE OPERATION ===
    // Both archive and create must succeed or fail together.
    // @Transactional on this use case + the delegation to archiveOperation + createOperation
    // ensures everything runs in a single database transaction.
    // We archive first (frees capacity/count at the old location), then create the replacement.

    archiveOperation.archive(old);

    // Force correct BUC reuse and let Create handle fresh timestamps + validations
    newWarehouse.businessUnitCode = old.businessUnitCode;

    createOperation.create(newWarehouse);
  }
}
