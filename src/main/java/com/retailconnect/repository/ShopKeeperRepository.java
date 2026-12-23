package com.retailconnect.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.retailconnect.entity.LoginDetailsShopkeer;
import com.retailconnect.enums.VerificationStatus;

public interface ShopKeeperRepository
        extends JpaRepository<LoginDetailsShopkeer, Long> {

    @Query("SELECT COUNT(s) FROM LoginDetailsShopkeer s WHERE s.status = :status")
    long countShopkeepersByStatus(
            @Param("status") VerificationStatus status
    );

    List<LoginDetailsShopkeer> findByStatus(VerificationStatus status);
}
