package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;

import io.quarkus.test.junit.QuarkusIntegrationTest;
import org.junit.jupiter.api.Test;

/**
 * End-to-end tests for the Warehouse API.
 *
 * <p>Assertions use JSON paths (not raw-body substring matching) and every mutating test owns the
 * warehouse it touches (its own unique Business Unit Code + an otherwise-unused location), so the
 * suite is independent of execution order and never mutates the shared seed warehouses.
 */
@QuarkusIntegrationTest
public class WarehouseEndpointIT {

  private static final String PATH = "warehouse";

  @Test
  public void testListContainsSeededWarehouses() {
    given()
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .body("businessUnitCode", hasItem("MWH.001"))
        .body("businessUnitCode", hasItem("MWH.012"))
        .body("businessUnitCode", hasItem("MWH.023"));
  }

  @Test
  public void testCreateNewWarehouse() {
    String buc = "MWH.IT-CREATE";

    given()
        .contentType("application/json")
        .body(warehouseJson(buc, "EINDHOVEN-001", 40, 12))
        .when()
        .post(PATH)
        .then()
        // NOTE: the generated Warehouse contract returns the bean directly, so JAX-RS responds
        // 200 here even though the OpenAPI spec documents 201 (known contract mismatch).
        .statusCode(200)
        .body("businessUnitCode", is(buc))
        .body("location", is("EINDHOVEN-001"));

    given()
        .when()
        .get(PATH + "/" + buc)
        .then()
        .statusCode(200)
        .body("businessUnitCode", is(buc));
  }

  @Test
  public void testCreateThenArchiveOwnWarehouse() {
    String buc = "MWH.IT-ARCHIVE";

    // Create our own warehouse at an otherwise-unused location.
    given()
        .contentType("application/json")
        .body(warehouseJson(buc, "ZWOLLE-002", 20, 5))
        .when()
        .post(PATH)
        .then()
        .statusCode(200); // generated Warehouse contract returns the bean -> 200 (see note above)

    // It is visible while active.
    given().when().get(PATH).then().statusCode(200).body("businessUnitCode", hasItem(buc));

    // Archive it.
    given().when().delete(PATH + "/" + buc).then().statusCode(204);

    // It is no longer returned, and is no longer fetchable by id.
    given().when().get(PATH).then().statusCode(200).body("businessUnitCode", not(hasItem(buc)));
    given().when().get(PATH + "/" + buc).then().statusCode(404);
  }

  // --- negative paths ---------------------------------------------------------------------

  @Test
  public void testCreateRejectsDuplicateBusinessUnitCode() {
    given()
        .contentType("application/json")
        .body(warehouseJson("MWH.001", "ZWOLLE-001", 10, 1)) // MWH.001 is a seed warehouse
        .when()
        .post(PATH)
        .then()
        .statusCode(400)
        .body("error", containsString("already exists"));
  }

  @Test
  public void testCreateRejectsUnknownLocation() {
    given()
        .contentType("application/json")
        .body(warehouseJson("MWH.IT-BADLOC", "NOWHERE-999", 10, 1))
        .when()
        .post(PATH)
        .then()
        .statusCode(400)
        .body("error", containsString("location"));
  }

  @Test
  public void testCreateRejectsCapacityExceedingLocationMax() {
    // ZWOLLE-002 has maxCapacity 50; a single 60-capacity warehouse exceeds it.
    given()
        .contentType("application/json")
        .body(warehouseJson("MWH.IT-CAP", "ZWOLLE-002", 60, 0))
        .when()
        .post(PATH)
        .then()
        .statusCode(400);
  }

  @Test
  public void testCreateRejectsStockExceedingCapacity() {
    given()
        .contentType("application/json")
        .body(warehouseJson("MWH.IT-STOCK", "EINDHOVEN-001", 10, 50))
        .when()
        .post(PATH)
        .then()
        .statusCode(400)
        .body("error", containsString("Stock"));
  }

  @Test
  public void testGetUnknownWarehouseReturns404() {
    given().when().get(PATH + "/DOES-NOT-EXIST").then().statusCode(404);
  }

  @Test
  public void testArchiveUnknownWarehouseReturns404() {
    given().when().delete(PATH + "/DOES-NOT-EXIST").then().statusCode(404);
  }

  @Test
  public void testReplaceRejectsStockMismatch() {
    // Seed MWH.012 has stock 5; a replacement with a different stock must be rejected (400)
    // and must NOT archive the existing warehouse.
    given()
        .contentType("application/json")
        .body(warehouseJson("MWH.012", "AMSTERDAM-001", 50, 9)) // stock 9 != 5
        .when()
        .post(PATH + "/MWH.012/replacement")
        .then()
        .statusCode(400);

    // MWH.012 is still active.
    given().when().get(PATH + "/MWH.012").then().statusCode(200).body("businessUnitCode", is("MWH.012"));
  }

  @Test
  public void testReplaceUnknownWarehouseReturns404() {
    given()
        .contentType("application/json")
        .body(warehouseJson("DOES-NOT-EXIST", "AMSTERDAM-001", 50, 5))
        .when()
        .post(PATH + "/DOES-NOT-EXIST/replacement")
        .then()
        .statusCode(404);
  }

  private static String warehouseJson(String buc, String location, int capacity, int stock) {
    return """
        {
          "businessUnitCode": "%s",
          "location": "%s",
          "capacity": %d,
          "stock": %d
        }
        """.formatted(buc, location, capacity, stock);
  }
}
