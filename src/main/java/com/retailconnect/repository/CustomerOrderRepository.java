package com.retailconnect.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import jakarta.persistence.LockModeType;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {
    List<CustomerOrder> findByCustomerIdOrderByIdDesc(Long customerId);
    List<CustomerOrder> findByShopIdAndStatusNotOrderByIdDesc(Long shopId, OrderStatus status);
    long countByStatus(OrderStatus status);
    long countByShopIdAndStatus(Long shopId, OrderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM CustomerOrder o WHERE o.id = :id")
    Optional<CustomerOrder> lockById(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(i.unitPrice * i.quantity), 0) FROM OrderItem i WHERE i.order.shop.id = :shopId AND i.order.status = :status")
    BigDecimal deliveredItemSales(@Param("shopId") Long shopId, @Param("status") OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.deliveryFee), 0) FROM CustomerOrder o WHERE o.shop.id = :shopId AND o.status = :status")
    BigDecimal deliveredFees(@Param("shopId") Long shopId, @Param("status") OrderStatus status);
}
