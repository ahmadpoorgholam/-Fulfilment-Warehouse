package com.fulfilment.application.monolith.fulfillment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FulfillmentRulesTest {

    @Test
    void shouldAllowUpToTwoWarehousesPerProductPerStore() {
        assertFalse(FulfillmentRules.wouldExceedProductWarehouseLimit(0));
        assertFalse(FulfillmentRules.wouldExceedProductWarehouseLimit(1));
        assertTrue(FulfillmentRules.wouldExceedProductWarehouseLimit(2));
    }

    @Test
    void shouldAllowUpToThreeWarehousesPerStore() {
        assertFalse(FulfillmentRules.wouldExceedStoreWarehouseLimit(2, true));   // 2 existing + 1 new = 3 → OK
        assertTrue(FulfillmentRules.wouldExceedStoreWarehouseLimit(3, true));    // already at limit + new
        assertFalse(FulfillmentRules.wouldExceedStoreWarehouseLimit(3, false));  // adding duplicate warehouse is allowed by this rule (other rule catches it)
    }

    @Test
    void shouldAllowUpToFiveProductsPerWarehouse() {
        assertFalse(FulfillmentRules.wouldExceedWarehouseProductLimit(4, true));
        assertTrue(FulfillmentRules.wouldExceedWarehouseProductLimit(5, true));
        assertFalse(FulfillmentRules.wouldExceedWarehouseProductLimit(5, false)); // same product again
    }

    @Test
    void storeLimitIgnoresNonNewWarehousesEvenAboveTheCap() {
        // Defensive: re-using an already-linked warehouse must never trip the store cap,
        // regardless of the current count, because it adds no new distinct warehouse.
        assertFalse(FulfillmentRules.wouldExceedStoreWarehouseLimit(4, false));
        assertFalse(FulfillmentRules.wouldExceedStoreWarehouseLimit(0, false));
    }

    @Test
    void warehouseProductLimitIgnoresNonNewProductsEvenAboveTheCap() {
        assertFalse(FulfillmentRules.wouldExceedWarehouseProductLimit(6, false));
        assertFalse(FulfillmentRules.wouldExceedWarehouseProductLimit(0, false));
    }

    @Test
    void messagesIncludeTheRelevantIdentifiers() {
        assertTrue(FulfillmentRules.productLimitMessage(7L, 3L).contains("7"));
        assertTrue(FulfillmentRules.productLimitMessage(7L, 3L).contains("3"));
        assertTrue(FulfillmentRules.storeLimitMessage(9L).contains("9"));
        assertTrue(FulfillmentRules.warehouseLimitMessage("MWH.001").contains("MWH.001"));
    }
}
