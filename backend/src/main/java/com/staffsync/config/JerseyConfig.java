package com.staffsync.config;

import com.staffsync.controller.AttendanceResource;
import com.staffsync.controller.AuthResource;
import com.staffsync.controller.DepartmentResource;
import com.staffsync.controller.EmployeeResource;
import com.staffsync.controller.LeaveResource;
import com.staffsync.controller.PayrollResource;
import com.staffsync.controller.ReportResource;
import com.staffsync.exception.GlobalExceptionMapper;
import com.staffsync.exception.ValidationExceptionMapper;
import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.context.annotation.Configuration;

import jakarta.ws.rs.ApplicationPath;

@Configuration
@ApplicationPath("/api")
public class JerseyConfig extends ResourceConfig {

    public JerseyConfig() {
        register(AuthResource.class);
        register(DepartmentResource.class);
        register(EmployeeResource.class);
        register(LeaveResource.class);
        register(AttendanceResource.class);
        register(PayrollResource.class);
        register(ReportResource.class);
        register(GlobalExceptionMapper.class);
        register(ValidationExceptionMapper.class);

        register(org.glassfish.jersey.jackson.JacksonFeature.class);
    }
}
