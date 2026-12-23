package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class DeliveryImage extends BaseEntity {
    @OneToOne(optional = false) @JoinColumn(unique = true)
    private CustomerOrder order;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private StoredImage image;
    @ManyToOne(optional = false)
    private LoginDetails uploadedBy;
    private LocalDateTime uploadedAt;
}
