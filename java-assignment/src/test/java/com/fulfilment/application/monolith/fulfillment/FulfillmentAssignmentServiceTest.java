package com.fulfilment.application.monolith.fulfillment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.products.Product;
import com.fulfilment.application.monolith.products.ProductRepository;
import com.fulfilment.application.monolith.stores.Store;
import com.fulfilment.application.monolith.stores.StoreRepository;
import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.adapters.time.FixedTimeProvider;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import jakarta.ws.rs.WebApplicationException;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pure unit tests for the fulfillment service. The {@link StoreRepository} seam lets us mock
 * every collaborator (no Panache statics, no DB), so we can cover the three cardinality limits,
 * the reference-existence checks, and the timestamp behavior deterministically.
 */
@ExtendWith(MockitoExtension.class)
class FulfillmentAssignmentServiceTest {

  @Mock private FulfillmentAssignmentRepository fulfillmentRepo;
  @Mock private ProductRepository productRepo;
  @Mock private WarehouseRepository warehouseRepo;
  @Mock private StoreRepository storeRepo;

  private static final LocalDateTime FIXED = LocalDateTime.of(2025, 1, 15, 10, 0);

  private static final Long STORE = 1L;
  private static final Long PRODUCT = 1L;
  private static final String WH = "MWH.001";

  private FulfillmentAssignmentService service;

  @BeforeEach
  void setUp() {
    service = new FulfillmentAssignmentService(
        fulfillmentRepo, productRepo, warehouseRepo, storeRepo, new FixedTimeProvider(FIXED));
  }

  // --- happy path -------------------------------------------------------------------------

  @Test
  void shouldAssignWhenAllRulesPassAndStampTimeFromTimeProvider() {
    stubReferencesExist();
    stubCounts(0, 0, 0, true, true);

    ArgumentCaptor<FulfillmentAssignment> captor = ArgumentCaptor.forClass(FulfillmentAssignment.class);

    FulfillmentAssignment result = service.assign(STORE, PRODUCT, WH);

    verify(fulfillmentRepo).persist(captor.capture());
    FulfillmentAssignment persisted = captor.getValue();
    assertEquals(STORE, persisted.storeId);
    assertEquals(PRODUCT, persisted.productId);
    assertEquals(WH, persisted.warehouseBusinessUnitCode);
    assertEquals(FIXED, persisted.assignedAt, "assignedAt must come from the injected TimeProvider");
    assertEquals(persisted, result);
  }

  // --- reference existence (400) ----------------------------------------------------------

  @Test
  void shouldReject400WhenStoreDoesNotExist() {
    when(storeRepo.findById(STORE)).thenReturn(null);

    WebApplicationException ex =
        assertThrows(WebApplicationException.class, () -> service.assign(STORE, PRODUCT, WH));
    assertEquals(400, ex.getResponse().getStatus());
    verify(fulfillmentRepo, never()).persist(any(FulfillmentAssignment.class));
  }

  @Test
  void shouldReject400WhenProductDoesNotExist() {
    when(storeRepo.findById(STORE)).thenReturn(new Store("TONSTAD"));
    when(productRepo.findById(PRODUCT)).thenReturn(null);

    WebApplicationException ex =
        assertThrows(WebApplicationException.class, () -> service.assign(STORE, PRODUCT, WH));
    assertEquals(400, ex.getResponse().getStatus());
  }

  @Test
  void shouldReject400WhenWarehouseDoesNotExist() {
    when(storeRepo.findById(STORE)).thenReturn(new Store("TONSTAD"));
    when(productRepo.findById(PRODUCT)).thenReturn(new Product("TONSTAD"));
    when(warehouseRepo.findByBusinessUnitCode(WH)).thenReturn(null);

    WebApplicationException ex =
        assertThrows(WebApplicationException.class, () -> service.assign(STORE, PRODUCT, WH));
    assertEquals(400, ex.getResponse().getStatus());
  }

  // --- cardinality rules (409) ------------------------------------------------------------

  @Test
  void shouldReject409WhenProductAlreadyFulfilledByTwoWarehouses() {
    stubReferencesExist();
    // product already has 2 warehouses at this store
    stubCounts(2, 2, 0, true, true);

    WebApplicationException ex =
        assertThrows(WebApplicationException.class, () -> service.assign(STORE, PRODUCT, WH));
    assertEquals(409, ex.getResponse().getStatus());
    verify(fulfillmentRepo, never()).persist(any(FulfillmentAssignment.class));
  }

  @Test
  void shouldReject409WhenStoreAlreadyHasThreeDistinctWarehouses() {
    stubReferencesExist();
    // 3 distinct warehouses already, and this one is new for the store -> would be the 4th
    stubCounts(0, 3, 0, true, true);

    WebApplicationException ex =
        assertThrows(WebApplicationException.class, () -> service.assign(STORE, PRODUCT, WH));
    assertEquals(409, ex.getResponse().getStatus());
  }

  @Test
  void shouldReject409WhenWarehouseAlreadyHandlesFiveProducts() {
    stubReferencesExist();
    // warehouse already handles 5 distinct products, and this product is new for it -> 6th
    stubCounts(0, 1, 5, false, true);

    WebApplicationException ex =
        assertThrows(WebApplicationException.class, () -> service.assign(STORE, PRODUCT, WH));
    assertEquals(409, ex.getResponse().getStatus());
  }

  // --- isNew flag interactions ------------------------------------------------------------

  @Test
  void shouldAllowAddingProductToExistingWarehouseEvenWhenStoreHasThreeWarehouses() {
    stubReferencesExist();
    // store is at the 3-warehouse limit, but the warehouse is NOT new for the store
    // (re-using an existing link for a different product) -> store rule must not trip
    stubCounts(0, 3, 1, false, true);

    service.assign(STORE, PRODUCT, WH); // must not throw

    verify(fulfillmentRepo).persist(any(FulfillmentAssignment.class));
  }

  // --- helpers ----------------------------------------------------------------------------

  private void stubReferencesExist() {
    when(storeRepo.findById(STORE)).thenReturn(new Store("TONSTAD"));
    when(productRepo.findById(PRODUCT)).thenReturn(new Product("TONSTAD"));
    when(warehouseRepo.findByBusinessUnitCode(WH)).thenReturn(new Warehouse());
  }

  private void stubCounts(
      long warehousesForProduct,
      long distinctWarehousesForStore,
      long distinctProductsForWarehouse,
      boolean newWarehouseForStore,
      boolean newProductForWarehouse) {
    when(fulfillmentRepo.countWarehousesForStoreProduct(STORE, PRODUCT)).thenReturn(warehousesForProduct);
    when(fulfillmentRepo.countDistinctWarehousesForStore(STORE)).thenReturn(distinctWarehousesForStore);
    when(fulfillmentRepo.countDistinctProductsForWarehouse(WH)).thenReturn(distinctProductsForWarehouse);
    when(fulfillmentRepo.isWarehouseNewForStore(STORE, WH)).thenReturn(newWarehouseForStore);
    when(fulfillmentRepo.isProductNewForWarehouse(WH, PRODUCT)).thenReturn(newProductForWarehouse);
  }
}
