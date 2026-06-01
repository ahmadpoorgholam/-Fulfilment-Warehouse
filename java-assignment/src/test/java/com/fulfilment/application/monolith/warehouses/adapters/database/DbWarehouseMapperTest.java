package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class DbWarehouseMapperTest {

  private static final LocalDateTime CREATED = LocalDateTime.of(2024, 7, 1, 0, 0);
  private static final LocalDateTime ARCHIVED = LocalDateTime.of(2025, 1, 1, 0, 0);

  @Test
  void toDomainCopiesAllFields() {
    DbWarehouse db = new DbWarehouse();
    db.businessUnitCode = "MWH.001";
    db.location = "ZWOLLE-001";
    db.capacity = 100;
    db.stock = 10;
    db.createdAt = CREATED;
    db.archivedAt = ARCHIVED;

    Warehouse domain = DbWarehouseMapper.toDomain(db);

    assertEquals("MWH.001", domain.businessUnitCode);
    assertEquals("ZWOLLE-001", domain.location);
    assertEquals(100, domain.capacity);
    assertEquals(10, domain.stock);
    assertEquals(CREATED, domain.createdAt);
    assertEquals(ARCHIVED, domain.archivedAt);
  }

  @Test
  void toEntityCopiesAllFields() {
    Warehouse domain = new Warehouse();
    domain.businessUnitCode = "MWH.002";
    domain.location = "AMSTERDAM-001";
    domain.capacity = 50;
    domain.stock = 5;
    domain.createdAt = CREATED;
    domain.archivedAt = null;

    DbWarehouse db = DbWarehouseMapper.toEntity(domain);

    assertEquals("MWH.002", db.businessUnitCode);
    assertEquals("AMSTERDAM-001", db.location);
    assertEquals(50, db.capacity);
    assertEquals(5, db.stock);
    assertEquals(CREATED, db.createdAt);
    assertNull(db.archivedAt);
  }

  @Test
  void roundTripPreservesValues() {
    Warehouse original = new Warehouse();
    original.businessUnitCode = "MWH.003";
    original.location = "TILBURG-001";
    original.capacity = 30;
    original.stock = 27;
    original.createdAt = CREATED;
    original.archivedAt = ARCHIVED;

    Warehouse roundTripped = DbWarehouseMapper.toDomain(DbWarehouseMapper.toEntity(original));

    assertEquals(original.businessUnitCode, roundTripped.businessUnitCode);
    assertEquals(original.location, roundTripped.location);
    assertEquals(original.capacity, roundTripped.capacity);
    assertEquals(original.stock, roundTripped.stock);
    assertEquals(original.createdAt, roundTripped.createdAt);
    assertEquals(original.archivedAt, roundTripped.archivedAt);
  }

  @Test
  void updateEntityNeverOverwritesCreatedAt() {
    DbWarehouse entity = new DbWarehouse();
    entity.businessUnitCode = "MWH.004";
    entity.createdAt = CREATED; // original creation timestamp

    Warehouse domain = new Warehouse();
    domain.businessUnitCode = "MWH.004";
    domain.location = "EINDHOVEN-001";
    domain.capacity = 70;
    domain.stock = 12;
    domain.createdAt = LocalDateTime.of(2099, 1, 1, 0, 0); // must be ignored
    domain.archivedAt = ARCHIVED;

    DbWarehouseMapper.updateEntity(entity, domain);

    assertEquals(CREATED, entity.createdAt, "createdAt must never be overwritten by an update");
    assertEquals("EINDHOVEN-001", entity.location);
    assertEquals(70, entity.capacity);
    assertEquals(12, entity.stock);
    assertEquals(ARCHIVED, entity.archivedAt);
  }

  @Test
  void nullInputsMapToNullAndAreIgnored() {
    assertNull(DbWarehouseMapper.toDomain(null));
    assertNull(DbWarehouseMapper.toEntity(null));
    // updateEntity must be a no-op (no NPE) when either side is null
    DbWarehouseMapper.updateEntity(null, new Warehouse());
    DbWarehouseMapper.updateEntity(new DbWarehouse(), null);
  }
}
