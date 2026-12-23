package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class Complaint extends BaseEntity {
    @ManyToOne(optional = false)
    private CustomerOrder order;
    @ManyToOne
    private Product product;
    @Enumerated(EnumType.STRING) @Column(length = 30)
    private ComplaintCategory category;
    @Column(nullable = false, length = 2000)
    private String description;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private StoredImage image;
    @Enumerated(EnumType.STRING) @Column(length = 30)
    private ComplaintStatus status = ComplaintStatus.OPEN;
}
