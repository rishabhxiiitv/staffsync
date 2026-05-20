package com.staffsync.controller;

import com.staffsync.dto.DepartmentRequest;
import com.staffsync.dto.DepartmentResponse;
import com.staffsync.service.DepartmentService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Path("/departments")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class DepartmentResource {

    private final DepartmentService departmentService;

    // GET /api/departments — all roles
    @GET
    public Response getAllDepartments() {
        List<DepartmentResponse> departments = departmentService.getAllDepartments();
        return Response.ok(departments).build();
    }

    // GET /api/departments/{id}
    @GET
    @Path("/{id}")
    public Response getDepartment(@PathParam("id") Long id) {
        return Response.ok(departmentService.getDepartmentById(id)).build();
    }

    // POST /api/departments [ADMIN]
    @POST
    @RolesAllowed("ADMIN")
    public Response createDepartment(@Valid DepartmentRequest request) {
        DepartmentResponse created = departmentService.createDepartment(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    // PUT /api/departments/{id} [ADMIN]
    @PUT
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response updateDepartment(@PathParam("id") Long id, @Valid DepartmentRequest request) {
        return Response.ok(departmentService.updateDepartment(id, request)).build();
    }

    // DELETE /api/departments/{id} [ADMIN]
    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response deactivateDepartment(@PathParam("id") Long id) {
        departmentService.deactivateDepartment(id);
        return Response.noContent().build();
    }
}
