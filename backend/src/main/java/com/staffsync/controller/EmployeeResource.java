package com.staffsync.controller;

import com.staffsync.dto.*;
import com.staffsync.service.EmployeeService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@Path("/employees")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class EmployeeResource {

    private final EmployeeService employeeService;

    // GET /api/employees?search=&departmentId=&role=&page=0&size=20
    @GET
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getAllEmployees(
            @QueryParam("search")       @DefaultValue("")   String search,
            @QueryParam("departmentId")                     Long   departmentId,
            @QueryParam("role")         @DefaultValue("")   String role,
            @QueryParam("page")         @DefaultValue("0")  int    page,
            @QueryParam("size")         @DefaultValue("20") int    size
    ) {
        PageResponse<UserResponse> result = employeeService.getAllEmployees(
                search, departmentId, role, page, size
        );
        return Response.ok(result).build();
    }

    // GET /api/employees/me — current user's own profile
    @GET
    @Path("/me")
    public Response getMyProfile() {
        return Response.ok(employeeService.getMyProfile()).build();
    }

    // GET /api/employees/{id}
    @GET
    @Path("/{id}")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getEmployee(@PathParam("id") Long id) {
        return Response.ok(employeeService.getEmployee(id)).build();
    }

    // POST /api/employees [ADMIN]
    @POST
    @RolesAllowed("ADMIN")
    public Response createEmployee(@Valid CreateEmployeeRequest request) {
        UserResponse created = employeeService.createEmployee(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    // PUT /api/employees/{id}
    @PUT
    @Path("/{id}")
    public Response updateEmployee(@PathParam("id") Long id, UpdateEmployeeRequest request) {
        return Response.ok(employeeService.updateEmployee(id, request)).build();
    }

    // DELETE /api/employees/{id} [ADMIN] — soft delete
    @DELETE
    @Path("/{id}")
    @RolesAllowed("ADMIN")
    public Response deactivateEmployee(@PathParam("id") Long id) {
        employeeService.deactivateEmployee(id);
        return Response.noContent().build();
    }
}
