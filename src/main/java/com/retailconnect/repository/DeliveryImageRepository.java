package com.retailconnect.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import jakarta.persistence.LockModeType;

public interface DeliveryImageRepository extends JpaRepository<DeliveryImage, Long> {
    Optional<DeliveryImage> findByOrderId(Long orderId);
    boolean existsByOrderId(Long orderId);
}
