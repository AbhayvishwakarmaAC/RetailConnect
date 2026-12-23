package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class Cart extends BaseEntity {
    @OneToOne(optional = false) @JoinColumn(unique = true)
    private LoginDetails customer;
}
