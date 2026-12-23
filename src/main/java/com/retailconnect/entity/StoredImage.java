package com.retailconnect.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor

public class StoredImage extends BaseEntity {
    @Lob 
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;
    @Lob @Column(columnDefinition = "MEDIUMBLOB")
    private byte[] thumbnail;
    @Column(nullable = false, length = 30)
    private String contentType;
}
