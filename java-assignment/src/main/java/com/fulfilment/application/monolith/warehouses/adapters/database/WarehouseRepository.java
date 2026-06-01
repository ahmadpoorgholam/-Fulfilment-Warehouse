package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

/**
 * Persistence adapter implementing the WarehouseStore port.
 * 
 * Responsibilities:
 * - Translate between domain model and database entity
 * - Enforce "active only" query semantics (archivedAt is null)
 * - No business logic here
 */
@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  @Override
  public List<Warehouse> getAll() {
    // Only active (non-archived) warehouses are visible through the domain
    return this.list("archivedAt is null").stream()
        .map(DbWarehouseMapper::toDomain)
        .toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    DbWarehouse db = DbWarehouseMapper.toEntity(warehouse);
    persist(db);
  }

  @Override
  public void update(Warehouse warehouse) {
    DbWarehouse db = find("businessUnitCode = ?1 and archivedAt is null", warehouse.businessUnitCode)
        .firstResult();

    if (db != null) {
      DbWarehouseMapper.updateEntity(db, warehouse);
      // createdAt is never modified after initial creation
    }
  }

  @Override
  public void remove(Warehouse warehouse) {
    DbWarehouse db = find("businessUnitCode = ?1", warehouse.businessUnitCode).firstResult();
    if (db != null) {
      delete(db);
    }
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    if (buCode == null) {
      return null;
    }
    return find("businessUnitCode = ?1 and archivedAt is null", buCode)
        .firstResultOptional()
        .map(DbWarehouseMapper::toDomain)
        .orElse(null);
  }
}
