package com.fulfilment.application.monolith.fulfillment;

/**
 * Pure business rules for fulfillment assignments.
 * No persistence or side effects — fully unit testable.
 */
public final class FulfillmentRules {

    private FulfillmentRules() {}

    public static final int MAX_WAREHOUSES_PER_PRODUCT_PER_STORE = 2;
    public static final int MAX_WAREHOUSES_PER_STORE = 3;
    public static final int MAX_PRODUCTS_PER_WAREHOUSE = 5;

    /**
     * Checks if assigning this warehouse to the (store, product) would violate the per-product limit.
     */
    public static boolean wouldExceedProductWarehouseLimit(long currentWarehousesForThisProductAtStore) {
        return currentWarehousesForThisProductAtStore >= MAX_WAREHOUSES_PER_PRODUCT_PER_STORE;
    }

    /**
     * Checks if adding one more warehouse to this store would exceed the store's total warehouse limit.
     * Note: we pass the *current* distinct count. The caller decides whether the warehouse is new for the store.
     */
    public static boolean wouldExceedStoreWarehouseLimit(long currentDistinctWarehousesForStore, boolean isNewWarehouseForStore) {
        long projected = currentDistinctWarehousesForStore + (isNewWarehouseForStore ? 1 : 0);
        return projected > MAX_WAREHOUSES_PER_STORE;
    }

    /**
     * Checks if adding this product to the warehouse would exceed the warehouse's product type limit.
     */
    public static boolean wouldExceedWarehouseProductLimit(long currentDistinctProductsForWarehouse, boolean isNewProductForWarehouse) {
        long projected = currentDistinctProductsForWarehouse + (isNewProductForWarehouse ? 1 : 0);
        return projected > MAX_PRODUCTS_PER_WAREHOUSE;
    }

    public static String productLimitMessage(Long productId, Long storeId) {
        return "Product " + productId + " at store " + storeId + " is already fulfilled by the maximum of " +
               MAX_WAREHOUSES_PER_PRODUCT_PER_STORE + " warehouses";
    }

    public static String storeLimitMessage(Long storeId) {
        return "Store " + storeId + " is already fulfilled by the maximum of " +
               MAX_WAREHOUSES_PER_STORE + " warehouses";
    }

    public static String warehouseLimitMessage(String warehouseBuCode) {
        return "Warehouse " + warehouseBuCode + " already fulfills the maximum of " +
               MAX_PRODUCTS_PER_WAREHOUSE + " product types";
    }
}
