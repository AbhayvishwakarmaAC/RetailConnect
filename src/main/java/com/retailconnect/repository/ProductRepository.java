package com.retailconnect.repository;

import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.Param;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByShopIdAndDeletedFalseOrderByIdDesc(Long shopId);
    List<Product> findByDeletedFalseOrderByIdDesc();
    long countByDeletedFalse();

    @Query("""
        SELECT p FROM Product p WHERE p.shop.id IN :shopIds AND p.active = true AND p.deleted = false
        AND LOWER(p.name) LIKE LOWER(CONCAT('%', :q, '%'))
        AND (:categoryId IS NULL OR p.category.id = :categoryId)""")
    List<Product> search(@Param("shopIds") Collection<Long> shopIds, @Param("q") String q,
                         @Param("categoryId") Long categoryId, Sort sort);

    /** Atomic update: affects 0 rows if stock is too low, so two buyers can never oversell. */
    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock - :qty WHERE p.id = :id AND p.stock >= :qty AND p.active = true AND p.deleted = false")
    int reduceStock(@Param("id") Long id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stock = p.stock + :qty WHERE p.id = :id")
    int restoreStock(@Param("id") Long id, @Param("qty") int qty);
}
