package com.fulfilment.application.monolith.fulfillment;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class FulfillmentAssignmentRepository implements PanacheRepository<FulfillmentAssignment> {

    public List<FulfillmentAssignment> findByStoreId(Long storeId) {
        return list("storeId", storeId);
    }

    public boolean existsByStoreAndProductAndWarehouse(Long storeId, Long productId, String buCode) {
        return count("storeId = ?1 and productId = ?2 and warehouseBusinessUnitCode = ?3",
                     storeId, productId, buCode) > 0;
    }

    /**
     * True if the warehouse is not yet linked to this store (i.e. assigning it would add a new
     * distinct warehouse to the store's count).
     */
    public boolean isWarehouseNewForStore(Long storeId, String buCode) {
        return count("storeId = ?1 and warehouseBusinessUnitCode = ?2", storeId, buCode) == 0;
    }

    /**
     * True if the product is not yet handled by this warehouse (i.e. assigning it would add a new
     * distinct product type to the warehouse's count).
     */
    public boolean isProductNewForWarehouse(String buCode, Long productId) {
        return count("warehouseBusinessUnitCode = ?1 and productId = ?2", buCode, productId) == 0;
    }

    /**
     * Count distinct warehouses currently assigned to a given store.
     */
    public long countDistinctWarehousesForStore(Long storeId) {
        return getEntityManager()
                .createQuery(
                    "SELECT COUNT(DISTINCT f.warehouseBusinessUnitCode) FROM FulfillmentAssignment f WHERE f.storeId = :storeId",
                    Long.class)
                .setParameter("storeId", storeId)
                .getSingleResult();
    }

    /**
     * Count how many warehouses already fulfill a specific (store, product) pair.
     */
    public long countWarehousesForStoreProduct(Long storeId, Long productId) {
        return count("storeId = ?1 and productId = ?2", storeId, productId);
    }

    /**
     * Count distinct products a warehouse is assigned to (globally).
     */
    public long countDistinctProductsForWarehouse(String buCode) {
        return getEntityManager()
                .createQuery(
                    "SELECT COUNT(DISTINCT f.productId) FROM FulfillmentAssignment f WHERE f.warehouseBusinessUnitCode = :buCode",
                    Long.class)
                .setParameter("buCode", buCode)
                .getSingleResult();
    }
}
