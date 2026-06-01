package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.exceptions.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.usecases.ArchiveWarehouseUseCase;
import com.fulfilment.application.monolith.warehouses.domain.usecases.CreateWarehouseUseCase;
import com.fulfilment.application.monolith.warehouses.domain.usecases.ReplaceWarehouseUseCase;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.WebApplicationException;
import java.util.List;

/**
 * REST adapter for Warehouse operations.
 * 
 * Responsibilities (kept deliberately thin):
 * - HTTP concerns (status codes, exception mapping)
 * - Orchestration of use cases
 * - DTO <-> Domain mapping (delegated to WarehouseMapper)
 * 
 * Business logic lives in Use Cases.
 * Persistence concerns live in WarehouseRepository.
 */
@RequestScoped
public class WarehouseResourceImpl implements WarehouseResource {

  @Inject private WarehouseRepository warehouseRepository;

  @Inject private CreateWarehouseUseCase createWarehouseUseCase;
  @Inject private ArchiveWarehouseUseCase archiveWarehouseUseCase;
  @Inject private ReplaceWarehouseUseCase replaceWarehouseUseCase;

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseRepository.getAll().stream()
        .map(WarehouseMapper::toApi)
        .toList();
  }

  @Override
  public Warehouse createANewWarehouseUnit(@NotNull Warehouse data) {
    var domain = WarehouseMapper.toDomain(data);
    try {
      createWarehouseUseCase.create(domain);
    } catch (IllegalArgumentException e) {
      throw new WebApplicationException(e.getMessage(), 400);
    }

    var created = warehouseRepository.findByBusinessUnitCode(domain.businessUnitCode);
    if (created == null) {
      throw new WebApplicationException("Failed to create warehouse", 500);
    }
    return WarehouseMapper.toApi(created);
  }

  @Override
  public Warehouse getAWarehouseUnitByID(String id) {
    var w = warehouseRepository.findByBusinessUnitCode(id);
    if (w == null) {
      throw new WebApplicationException("Warehouse unit not found: " + id, 404);
    }
    return WarehouseMapper.toApi(w);
  }

  @Override
  public void archiveAWarehouseUnitByID(String id) {
    var toArchive = warehouseRepository.findByBusinessUnitCode(id);
    if (toArchive == null) {
      throw new WebApplicationException("Warehouse unit not found: " + id, 404);
    }
    try {
      archiveWarehouseUseCase.archive(toArchive);
    } catch (WarehouseNotFoundException e) {
      throw new WebApplicationException(e.getMessage(), 404);
    } catch (IllegalArgumentException e) {
      throw new WebApplicationException(e.getMessage(), 400);
    }
  }

  @Override
  public Warehouse replaceTheCurrentActiveWarehouse(
      String businessUnitCode, @NotNull Warehouse data) {

    var domain = WarehouseMapper.toDomain(data);
    domain.businessUnitCode = businessUnitCode;

    try {
      replaceWarehouseUseCase.replace(domain);
    } catch (WarehouseNotFoundException e) {
      throw new WebApplicationException(e.getMessage(), 404);
    } catch (IllegalArgumentException e) {
      throw new WebApplicationException(e.getMessage(), 400);
    }

    var replaced = warehouseRepository.findByBusinessUnitCode(businessUnitCode);
    if (replaced == null) {
      throw new WebApplicationException("Replacement failed", 500);
    }
    return WarehouseMapper.toApi(replaced);
  }
}
