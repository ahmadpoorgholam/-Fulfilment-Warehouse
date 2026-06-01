package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.warehouse.api.beans.Warehouse;

/**
 * Mapper between API DTOs and domain models.
 * Keeps the Resource layer thin and focused on HTTP concerns.
 */
public class WarehouseMapper {

  private WarehouseMapper() {
    // utility class
  }

  public static com.fulfilment.application.monolith.warehouses.domain.models.Warehouse toDomain(Warehouse api) {
    if (api == null) {
      return null;
    }

    var domain = new com.fulfilment.application.monolith.warehouses.domain.models.Warehouse();
    domain.businessUnitCode = api.getBusinessUnitCode();
    domain.location = api.getLocation();
    domain.capacity = api.getCapacity();
    domain.stock = api.getStock();
    // Note: We deliberately ignore api.getId() — businessUnitCode is the stable identifier
    return domain;
  }

  public static Warehouse toApi(com.fulfilment.application.monolith.warehouses.domain.models.Warehouse domain) {
    if (domain == null) {
      return null;
    }

    var api = new Warehouse();
    // Use businessUnitCode as the public identifier (more stable than DB id)
    api.setId(domain.businessUnitCode);
    api.setBusinessUnitCode(domain.businessUnitCode);
    api.setLocation(domain.location);
    api.setCapacity(domain.capacity);
    api.setStock(domain.stock);
    return api;
  }
}
