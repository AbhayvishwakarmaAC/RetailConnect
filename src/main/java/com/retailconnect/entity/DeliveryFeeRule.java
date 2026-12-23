package com.retailconnect.entity;

import java.math.BigDecimal;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter @NoArgsConstructor
@Table(name = "delivery_fee_rule")
public class DeliveryFeeRule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id")
    private LoginDetailsShopkeer shop;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal maximumOrderValue;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fee;
}
