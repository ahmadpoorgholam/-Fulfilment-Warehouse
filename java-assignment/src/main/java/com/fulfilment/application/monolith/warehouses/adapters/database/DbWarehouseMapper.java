package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;

/**
 * Mapper between database entity (DbWarehouse) and domain model.
 * Keeps the repository focused on persistence concerns only.
 */
public class DbWarehouseMapper {

  private DbWarehouseMapper() {}

  public static Warehouse toDomain(DbWarehouse db) {
    if (db == null) return null;

    var domain = new Warehouse();
    domain.businessUnitCode = db.businessUnitCode;
    domain.location = db.location;
    domain.capacity = db.capacity;
    domain.stock = db.stock;
    domain.createdAt = db.createdAt;
    domain.archivedAt = db.archivedAt;
    return domain;
  }

  public static DbWarehouse toEntity(Warehouse domain) {
    if (domain == null) return null;

    var entity = new DbWarehouse();
    entity.businessUnitCode = domain.businessUnitCode;
    entity.location = domain.location;
    entity.capacity = domain.capacity;
    entity.stock = domain.stock;
    entity.createdAt = domain.createdAt;
    entity.archivedAt = domain.archivedAt;
    return entity;
  }

  public static void updateEntity(DbWarehouse entity, Warehouse domain) {
    if (entity == null || domain == null) return;

    entity.location = domain.location;
    entity.capacity = domain.capacity;
    entity.stock = domain.stock;
    entity.archivedAt = domain.archivedAt;
    // createdAt is intentionally never overwritten
  }
}
