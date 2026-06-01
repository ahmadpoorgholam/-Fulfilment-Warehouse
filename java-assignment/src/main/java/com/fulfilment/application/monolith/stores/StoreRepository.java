package com.fulfilment.application.monolith.stores;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Repository for {@link Store}.
 *
 * <p>Mirrors the {@code ProductRepository} / {@code WarehouseRepository} pattern already used in
 * the codebase. Introduced so collaborators (e.g. the fulfillment service) can depend on an
 * injectable seam instead of {@code Store}'s static active-record methods, which makes them
 * unit-testable with Mockito.
 */
@ApplicationScoped
public class StoreRepository implements PanacheRepository<Store> {}
