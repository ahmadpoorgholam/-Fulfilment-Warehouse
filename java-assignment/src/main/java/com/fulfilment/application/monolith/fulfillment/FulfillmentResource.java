package com.fulfilment.application.monolith.fulfillment;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("store/{storeId}/fulfillments")
@ApplicationScoped
@Produces("application/json")
@Consumes("application/json")
@Tag(name = "Fulfillment", description = "Assign Warehouses to fulfill specific Products for Stores (BONUS feature)")
public class FulfillmentResource {

    @Inject FulfillmentAssignmentService service;

    @GET
    @Operation(summary = "List all fulfillment assignments for a store", description = "Returns the warehouses currently assigned to fulfill products for the given store.")
    public List<FulfillmentAssignment> list(@PathParam("storeId") Long storeId) {
        return service.listForStore(storeId);
    }

    @POST
    @Operation(summary = "Assign a warehouse to fulfill a product for a store", description = "Creates a fulfillment link. Enforces: max 2 warehouses per product per store, max 3 warehouses per store, max 5 products per warehouse.")
    public Response assign(@PathParam("storeId") Long storeId, AssignmentRequest request) {
        if (request == null || request.productId == null || request.warehouseBusinessUnitCode == null) {
            throw new WebApplicationException("productId and warehouseBusinessUnitCode are required", 400);
        }

        FulfillmentAssignment created = service.assign(storeId, request.productId, request.warehouseBusinessUnitCode);
        return Response.status(201).entity(created).build();
    }

    @DELETE
    @Path("{assignmentId}")
    @Operation(summary = "Remove a fulfillment assignment")
    public Response delete(@PathParam("assignmentId") Long assignmentId) {
        service.delete(assignmentId);
        return Response.status(204).build();
    }

    // Simple request DTO (kept local to the resource for minimal surface)
    public static class AssignmentRequest {
        public Long productId;
        public String warehouseBusinessUnitCode;
    }
}
