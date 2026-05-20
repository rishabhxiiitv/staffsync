package com.staffsync.repository;

import com.staffsync.model.Role;
import com.staffsync.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmployeeId(String employeeId);

    Page<User> findByIsActiveTrue(Pageable pageable);

    Page<User> findByDepartmentIdAndIsActiveTrue(Long departmentId, Pageable pageable);

    Page<User> findByRoleAndIsActiveTrue(Role role, Pageable pageable);

    @Query("""
            SELECT u FROM User u
            WHERE u.isActive = true
            AND (:search IS NULL
                 OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.lastName)  LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.email)     LIKE LOWER(CONCAT('%', :search, '%'))
                 OR LOWER(u.employeeId) LIKE LOWER(CONCAT('%', :search, '%')))
            AND (:departmentId IS NULL OR u.department.id = :departmentId)
            AND (:role IS NULL OR u.role = :role)
            """)
    Page<User> search(
            @Param("search") String search,
            @Param("departmentId") Long departmentId,
            @Param("role") Role role,
            Pageable pageable
    );
}
