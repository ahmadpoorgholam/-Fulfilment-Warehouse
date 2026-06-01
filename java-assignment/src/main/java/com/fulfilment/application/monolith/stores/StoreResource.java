package com.fulfilment.application.monolith.stores;

import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("store")
@ApplicationScoped
@Produces("application/json")
@Consumes("application/json")
public class StoreResource {

  @Inject LegacyStoreManagerGateway legacyStoreManagerGateway;

  /**
   * Self-injection of the CDI proxy. Allows calling @Transactional methods on ourselves so that
   * interceptor (REQUIRES_NEW) is applied. This guarantees the legacy gateway is only invoked
   * *after* the database transaction for the store change has committed.
   */
  @Inject StoreResource self;

  @GET
  public List<Store> get() {
    return Store.listAll(Sort.by("name"));
  }

  @GET
  @Path("{id}")
  public Store getSingle(Long id) {
    Store entity = Store.findById(id);
    if (entity == null) {
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }
    return entity;
  }

  @POST
  public Response create(Store store) {
    if (store.id != null) {
      throw new WebApplicationException("Id was invalidly set on request.", 422);
    }

    // Delegate persistence to a method with its own REQUIRES_NEW transaction.
    // The call returns only after that tx has committed.
    Store persisted = self.persistNewStore(store);

    legacyStoreManagerGateway.createStoreOnLegacySystem(persisted);

    return Response.ok(persisted).status(201).build();
  }

  /**
   * Runs in its own transaction (REQUIRES_NEW). Returns only after successful commit.
   * This ensures the legacy system is never notified of uncommitted store data.
   */
  @Transactional(Transactional.TxType.REQUIRES_NEW)
  public Store persistNewStore(Store store) {
    store.persist();
    return store;
  }

  @PUT
  @Path("{id}")
  public Store update(Long id, Store updatedStore) {
    if (updatedStore.name == null) {
      throw new WebApplicationException("Store Name was not set on request.", 422);
    }

    Store entity = Store.findById(id);

    if (entity == null) {
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }

    // Delegate the mutation to a REQUIRES_NEW tx method so legacy call happens strictly after commit.
    Store persisted = self.updateStoreInTx(id, updatedStore);

    legacyStoreManagerGateway.updateStoreOnLegacySystem(updatedStore);

    return persisted;
  }

  @Transactional(Transactional.TxType.REQUIRES_NEW)
  public Store updateStoreInTx(Long id, Store updatedStore) {
    Store entity = Store.findById(id);
    if (entity == null) {
      // Should not happen (checked by caller) but keep tx consistent.
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }
    entity.name = updatedStore.name;
    entity.quantityProductsInStock = updatedStore.quantityProductsInStock;
    return entity;
  }

  @PATCH
  @Path("{id}")
  public Store patch(Long id, Store updatedStore) {
    if (updatedStore.name == null) {
      throw new WebApplicationException("Store Name was not set on request.", 422);
    }

    Store entity = Store.findById(id);

    if (entity == null) {
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }

    // Delegate mutation to REQUIRES_NEW tx helper (legacy only after commit).
    Store persisted = self.patchStoreInTx(id, updatedStore);

    legacyStoreManagerGateway.updateStoreOnLegacySystem(updatedStore);

    return persisted;
  }

  @Transactional(Transactional.TxType.REQUIRES_NEW)
  public Store patchStoreInTx(Long id, Store updatedStore) {
    Store entity = Store.findById(id);
    if (entity == null) {
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }

    if (updatedStore.name != null) {
      entity.name = updatedStore.name;
    }

    if (updatedStore.quantityProductsInStock != 0) {
      entity.quantityProductsInStock = updatedStore.quantityProductsInStock;
    }

    return entity;
  }

  @DELETE
  @Path("{id}")
  public Response delete(Long id) {
    Store entity = Store.findById(id);
    if (entity == null) {
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }

    // Delegate delete to a REQUIRES_NEW tx so the legacy notification happens strictly after the DB change is committed.
    Store deleted = self.deleteStoreInTx(id);

    legacyStoreManagerGateway.deleteStoreOnLegacySystem(deleted);

    return Response.status(204).build();
  }

  /**
   * Runs in its own transaction (REQUIRES_NEW). Deletes the store and returns a snapshot
   * for the legacy system notification. The caller (public delete) invokes legacy only after this tx commits.
   */
  @Transactional(Transactional.TxType.REQUIRES_NEW)
  public Store deleteStoreInTx(Long id) {
    Store entity = Store.findById(id);
    if (entity == null) {
      throw new WebApplicationException("Store with id of " + id + " does not exist.", 404);
    }
    entity.delete();
    return entity;
  }
}
