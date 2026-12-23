
package com.retailconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.retailconnect.entity.LoginDetails;
import com.retailconnect.enums.Role;

public interface UserRepository extends JpaRepository<LoginDetails, Long> {

    Optional<LoginDetails> findByEmail(String email);
    
    List<LoginDetails> findByIsActiveTrue();
    
    List<LoginDetails> findByIsActiveFalse();
    
//    List<LoginDetails> find();
    
    
    // Count total customers
    @Query("SELECT COUNT(u) FROM LoginDetails u WHERE u.role = :role")
    long countUsersByRole(@Param("role") Role role);

    // Count active customers
    @Query("SELECT COUNT(u) FROM LoginDetails u WHERE u.role = :role AND u.isActive = true")
    long countActiveUsers(@Param("role") Role role);

    // Count inactive customers
    @Query("SELECT COUNT(u) FROM LoginDetails u WHERE u.role = :role AND u.isActive = false")
    long countInactiveUsers(@Param("role") Role role);

    boolean existsByRole(Role role);
}
