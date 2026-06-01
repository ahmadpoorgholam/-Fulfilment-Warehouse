package com.fulfilment.application.monolith.fulfillment;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;

import io.quarkus.test.junit.QuarkusIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * End-to-end tests for the fulfillment bonus feature.
 *
 * <p>Integration tests share one packaged application + database, so each test is made
 * <b>self-contained</b>: it creates its own store / warehouses / products as needed and asserts
 * only on entities it owns. No test relies on another test's data or on execution order.
 */
@QuarkusIntegrationTest
public class FulfillmentEndpointIT {

    private static final String STORE = "store";
    private static final String WAREHOUSE = "warehouse";
    private static final String PRODUCT = "product";

    @Test
    void shouldCreateAndListFulfillmentAssignment() {
        long storeId = createStore("FF-LIST-STORE");
        long productId = createProduct("FF-LIST-PRODUCT");
        String warehouse = "MWH.012"; // seed warehouse, used read-only

        assign(storeId, productId, warehouse)
            .then()
            .statusCode(201)
            .body("warehouseBusinessUnitCode", is(warehouse))
            .body("storeId", is((int) storeId))
            .body("productId", is((int) productId));

        given()
            .when()
            .get(STORE + "/" + storeId + "/fulfillments")
            .then()
            .statusCode(200)
            .body("warehouseBusinessUnitCode", hasItem(warehouse));
    }

    @Test
    void shouldReject409WhenExceedingProductWarehouseLimit() {
        long storeId = createStore("FF-PROD-LIMIT-STORE");
        long productId = createProduct("FF-PROD-LIMIT-PRODUCT");

        // Two distinct warehouses for the same (store, product) is allowed.
        assign(storeId, productId, "MWH.001").then().statusCode(201);
        assign(storeId, productId, "MWH.012").then().statusCode(201);

        // The third warehouse for the same (store, product) must be rejected.
        assign(storeId, productId, "MWH.023")
            .then()
            .statusCode(409)
            .body("error", containsString("maximum of 2 warehouses"));
    }

    @Test
    void shouldReject409WhenExceedingStoreWarehouseLimit() {
        long storeId = createStore("FF-STORE-LIMIT-STORE");
        long p1 = createProduct("FF-SL-P1");
        long p2 = createProduct("FF-SL-P2");
        long p3 = createProduct("FF-SL-P3");
        long p4 = createProduct("FF-SL-P4");

        // Three distinct warehouses for the store (each a different product) is allowed.
        assign(storeId, p1, "MWH.001").then().statusCode(201);
        assign(storeId, p2, "MWH.012").then().statusCode(201);
        assign(storeId, p3, "MWH.023").then().statusCode(201);

        // A fourth, distinct warehouse for this store must be rejected.
        String fourth = createWarehouse("MWH.SL01", "VETSBY-001", 40, 0);
        assign(storeId, p4, fourth)
            .then()
            .statusCode(409)
            .body("error", containsString("maximum of 3 warehouses"));
    }

    @Test
    void shouldReject409WhenExceedingWarehouseProductLimit() {
        long storeId = createStore("FF-WH-LIMIT-STORE");
        String warehouse = createWarehouse("MWH.WPL01", "HELMOND-001", 40, 0);

        // Five distinct products on one warehouse is allowed (one store, one warehouse).
        for (int i = 1; i <= 5; i++) {
            long productId = createProduct("FF-WPL-P" + i);
            assign(storeId, productId, warehouse).then().statusCode(201);
        }

        // The sixth distinct product on the same warehouse must be rejected.
        long sixth = createProduct("FF-WPL-P6");
        assign(storeId, sixth, warehouse)
            .then()
            .statusCode(409)
            .body("error", containsString("maximum of 5 product types"));
    }

    @Test
    void shouldReturn400ForUnknownWarehouse() {
        long storeId = createStore("FF-BADWH-STORE");
        long productId = createProduct("FF-BADWH-PRODUCT");

        assign(storeId, productId, "DOES-NOT-EXIST")
            .then()
            .statusCode(400)
            .body("error", containsString("Active warehouse not found"));
    }

    // --- helpers ----------------------------------------------------------------------------

    private io.restassured.response.Response assign(long storeId, long productId, String warehouse) {
        String body = """
            {
              "productId": %d,
              "warehouseBusinessUnitCode": "%s"
            }
            """.formatted(productId, warehouse);
        return given()
            .contentType("application/json")
            .body(body)
            .when()
            .post(STORE + "/" + storeId + "/fulfillments");
    }

    private long createStore(String name) {
        return given()
            .contentType("application/json")
            .body("{ \"name\": \"" + name + "\", \"quantityProductsInStock\": 0 }")
            .when()
            .post(STORE)
            .then()
            .statusCode(201)
            .extract()
            .jsonPath()
            .getLong("id");
    }

    private long createProduct(String name) {
        return given()
            .contentType("application/json")
            .body("{ \"name\": \"" + name + "\" }")
            .when()
            .post(PRODUCT)
            .then()
            .statusCode(201)
            .extract()
            .jsonPath()
            .getLong("id");
    }

    /** Creates a warehouse and returns its business unit code. */
    private String createWarehouse(String buc, String location, int capacity, int stock) {
        String body = """
            {
              "businessUnitCode": "%s",
              "location": "%s",
              "capacity": %d,
              "stock": %d
            }
            """.formatted(buc, location, capacity, stock);
        given()
            .contentType("application/json")
            .body(body)
            .when()
            .post(WAREHOUSE)
            .then()
            // generated Warehouse contract returns the bean directly -> JAX-RS responds 200
            .statusCode(200);
        return buc;
    }
}
