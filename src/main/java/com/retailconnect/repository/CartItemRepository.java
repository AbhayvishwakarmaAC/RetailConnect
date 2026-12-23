package com.retailconnect.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import jakarta.persistence.LockModeType;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByCartCustomerIdOrderById(Long customerId);
    Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);
}
