package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Verifies the Task-2 guarantee: the legacy system is notified only <b>after</b> the store change
 * is committed. We replace {@link LegacyStoreManagerGateway} with a mock so we can both (a) observe
 * that it is invoked and (b) make it fail and prove the committed store survives — which only holds
 * because persistence runs in its own (REQUIRES_NEW) transaction that commits before the call.
 */
@QuarkusTest
class StoreResourceTest {

  private LegacyStoreManagerGateway legacyMock;

  @BeforeEach
  void installMock() {
    legacyMock = mock(LegacyStoreManagerGateway.class);
    QuarkusMock.installMockForType(legacyMock, LegacyStoreManagerGateway.class);
  }

  @Test
  void createNotifiesLegacySystemAfterPersisting() {
    given()
        .contentType("application/json")
        .body("{ \"name\": \"SR-CREATE-OK\", \"quantityProductsInStock\": 7 }")
        .when()
        .post("store")
        .then()
        .statusCode(201);

    // Legacy notification happened for the created store.
    verify(legacyMock, timeout(1000)).createStoreOnLegacySystem(any(Store.class));

    // And the store is actually persisted.
    given().when().get("store").then().statusCode(200).body("name", hasItem("SR-CREATE-OK"));
  }

  @Test
  void storeRemainsCommittedEvenIfLegacyNotificationFails() {
    doThrow(new RuntimeException("legacy system down"))
        .when(legacyMock)
        .createStoreOnLegacySystem(any(Store.class));

    // The request fails because the (post-commit) legacy call throws.
    given()
        .contentType("application/json")
        .body("{ \"name\": \"SR-CREATE-LEGACY-FAIL\", \"quantityProductsInStock\": 3 }")
        .when()
        .post("store")
        .then()
        .statusCode(500);

    // Crucially, the store was already committed (REQUIRES_NEW) before the legacy call ran,
    // so the failure must NOT have rolled it back.
    given()
        .when()
        .get("store")
        .then()
        .statusCode(200)
        .body("name", hasItem("SR-CREATE-LEGACY-FAIL"));
  }
}
