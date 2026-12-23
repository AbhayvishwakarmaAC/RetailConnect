package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class OrderItem extends BaseEntity {
    @ManyToOne(optional = false)
    private CustomerOrder order;
    @ManyToOne(optional = false)
    private Product product;
    private String productName;
    @Column(precision = 10, scale = 2)
    private BigDecimal unitPrice;
    private int quantity;
}
