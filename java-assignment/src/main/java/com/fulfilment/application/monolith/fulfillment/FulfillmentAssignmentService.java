package com.fulfilment.application.monolith.fulfillment;

import com.fulfilment.application.monolith.products.ProductRepository;
import com.fulfilment.application.monolith.stores.StoreRepository;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.ports.TimeProvider;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.WebApplicationException;
import java.util.List;

@ApplicationScoped
public class FulfillmentAssignmentService {

    private final FulfillmentAssignmentRepository fulfillmentRepo;
    private final ProductRepository productRepo;
    private final WarehouseRepository warehouseRepo;   // re-uses existing active-only finder
    private final StoreRepository storeRepo;
    private final TimeProvider timeProvider;

    @Inject
    public FulfillmentAssignmentService(
            FulfillmentAssignmentRepository fulfillmentRepo,
            ProductRepository productRepo,
            WarehouseRepository warehouseRepo,
            StoreRepository storeRepo,
            TimeProvider timeProvider) {
        this.fulfillmentRepo = fulfillmentRepo;
        this.productRepo = productRepo;
        this.warehouseRepo = warehouseRepo;
        this.storeRepo = storeRepo;
        this.timeProvider = timeProvider;
    }

    /**
     * Assigns a warehouse to fulfill a product for a store.
     * All business rules and existence checks are enforced here.
     */
    @Transactional
    public FulfillmentAssignment assign(Long storeId, Long productId, String warehouseBusinessUnitCode) {
        // Basic existence + active checks
        validateReferences(storeId, productId, warehouseBusinessUnitCode);

        // Current state for rule evaluation
        long warehousesForThisProduct = fulfillmentRepo.countWarehousesForStoreProduct(storeId, productId);
        long distinctWarehousesForStore = fulfillmentRepo.countDistinctWarehousesForStore(storeId);
        long distinctProductsForWarehouse = fulfillmentRepo.countDistinctProductsForWarehouse(warehouseBusinessUnitCode);

        boolean isNewWarehouseForStore =
                fulfillmentRepo.isWarehouseNewForStore(storeId, warehouseBusinessUnitCode);

        boolean isNewProductForWarehouse =
                fulfillmentRepo.isProductNewForWarehouse(warehouseBusinessUnitCode, productId);

        // Rule violations
        if (FulfillmentRules.wouldExceedProductWarehouseLimit(warehousesForThisProduct)) {
            throw new WebApplicationException(FulfillmentRules.productLimitMessage(productId, storeId), 409);
        }

        if (FulfillmentRules.wouldExceedStoreWarehouseLimit(distinctWarehousesForStore, isNewWarehouseForStore)) {
            throw new WebApplicationException(FulfillmentRules.storeLimitMessage(storeId), 409);
        }

        if (FulfillmentRules.wouldExceedWarehouseProductLimit(distinctProductsForWarehouse, isNewProductForWarehouse)) {
            throw new WebApplicationException(FulfillmentRules.warehouseLimitMessage(warehouseBusinessUnitCode), 409);
        }

        // Create assignment
        FulfillmentAssignment assignment = new FulfillmentAssignment(storeId, productId, warehouseBusinessUnitCode);
        assignment.assignedAt = timeProvider.now();
        fulfillmentRepo.persist(assignment);
        return assignment;
    }

    public List<FulfillmentAssignment> listForStore(Long storeId) {
        return fulfillmentRepo.findByStoreId(storeId);
    }

    @Transactional
    public void delete(Long assignmentId) {
        FulfillmentAssignment existing = fulfillmentRepo.findById(assignmentId);
        if (existing == null) {
            throw new WebApplicationException("Fulfillment assignment not found: " + assignmentId, 404);
        }
        fulfillmentRepo.delete(existing);
    }

    private void validateReferences(Long storeId, Long productId, String warehouseBuCode) {
        var store = storeRepo.findById(storeId);
        if (store == null) {
            throw new WebApplicationException("Store not found: " + storeId, 400);
        }

        var product = productRepo.findById(productId);
        if (product == null) {
            throw new WebApplicationException("Product not found: " + productId, 400);
        }

        var warehouse = warehouseRepo.findByBusinessUnitCode(warehouseBuCode);
        if (warehouse == null) {
            throw new WebApplicationException("Active warehouse not found: " + warehouseBuCode, 400);
        }
    }
}
