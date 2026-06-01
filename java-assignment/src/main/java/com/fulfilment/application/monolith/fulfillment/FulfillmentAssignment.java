package com.fulfilment.application.monolith.fulfillment;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * Represents the association of a Warehouse fulfilling a specific Product for a specific Store.
 *
 * Business constraints (enforced in FulfillmentRules + Service):
 * - A Product can be fulfilled by at most 2 different Warehouses per Store.
 * - A Store can be fulfilled by at most 3 different Warehouses (across all its products).
 * - A Warehouse can handle at most 5 distinct Product types (global across stores).
 */
@Entity
@Table(
    name = "fulfillment_assignment",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_fulfillment_triple",
        columnNames = {"store_id", "product_id", "warehouse_business_unit_code"}
    )
)
public class FulfillmentAssignment extends PanacheEntity {

    @Column(name = "store_id", nullable = false)
    public Long storeId;

    @Column(name = "product_id", nullable = false)
    public Long productId;

    @Column(name = "warehouse_business_unit_code", nullable = false, length = 40)
    public String warehouseBusinessUnitCode;

    @Column(name = "assigned_at")
    public LocalDateTime assignedAt;

    public FulfillmentAssignment() {}

    public FulfillmentAssignment(Long storeId, Long productId, String warehouseBusinessUnitCode) {
        this.storeId = storeId;
        this.productId = productId;
        this.warehouseBusinessUnitCode = warehouseBusinessUnitCode;
    }
}
