package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class ComplaintMessage extends BaseEntity {
    @ManyToOne(optional = false)
    private Complaint complaint;
    @ManyToOne(optional = false)
    private LoginDetails sender;
    @Enumerated(EnumType.STRING) @Column(length = 20)
    private Audience audience;
    @Enumerated(EnumType.STRING) @Column(length = 30)
    private ComplaintStatus statusAfter;
    @Column(length = 2000)
    private String message;
    private LocalDateTime sentAt;
}
