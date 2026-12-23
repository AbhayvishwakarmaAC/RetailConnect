package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class Payment extends BaseEntity {
    @OneToOne(optional = false) @JoinColumn(unique = true)
    private CustomerOrder order;
    @Enumerated(EnumType.STRING) @Column(length = 10)
    private PaymentMethod method;
    @Enumerated(EnumType.STRING) @Column(length = 20)
    private PaymentStatus status;
    @Column(unique = true)
    private String razorpayOrderId;
    @Column(unique = true)
    private String razorpayPaymentId;
    private String refundId;
    private String failureReason;
    private LocalDateTime paidAt;
    private LocalDateTime refundedAt;

    /** Always the order total, so it is not stored twice. */
    public BigDecimal getAmount() {
        return order.getTotal();
    }
}
