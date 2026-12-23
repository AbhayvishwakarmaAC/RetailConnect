package com.retailconnect.entity;

import org.hibernate.annotations.Formula;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor
@Table(indexes = { @Index(columnList = "customer_id"), @Index(columnList = "shop_id, status") })
public class CustomerOrder extends BaseEntity {
    @ManyToOne(optional = false) @JoinColumn(name = "customer_id")
    private LoginDetails customer;
    @ManyToOne(optional = false) @JoinColumn(name = "shop_id")
    private LoginDetailsShopkeer shop;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private OrderStatus status;
    /** What the shop charged when the order was placed. */
    @Column(precision = 10, scale = 2)
    private BigDecimal deliveryFee;
    /** Calculated from the order lines on every load; not a stored column. */
    @Formula("(SELECT COALESCE(SUM(i.unit_price * i.quantity), 0) FROM order_item i WHERE i.order_id = id) + COALESCE(delivery_fee, 0)")
    private BigDecimal total;
    @Column(nullable = false, length = 500)
    private String deliveryAddress;
    private double distanceKm;
    private boolean stockReduced;
}
