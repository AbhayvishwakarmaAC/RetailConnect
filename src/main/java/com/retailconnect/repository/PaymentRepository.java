package com.retailconnect.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import jakarta.persistence.LockModeType;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrderId(Long orderId);
    List<Payment> findByOrderCustomerIdOrderByIdDesc(Long customerId);

    @Query("SELECT p.order.id FROM Payment p WHERE p.razorpayOrderId = :rzp")
    Optional<Long> orderIdFor(@Param("rzp") String razorpayOrderId);
}
