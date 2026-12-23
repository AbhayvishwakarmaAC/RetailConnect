package com.retailconnect.entity;

import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.retailconnect.enums.*;
import jakarta.persistence.*;
import lombok.*;

@Entity @Getter @Setter @NoArgsConstructor
@Table(indexes = { @Index(columnList = "shop_id"), @Index(columnList = "name") })
@DynamicUpdate
public class Product extends BaseEntity {
    @ManyToOne(optional = false) @JoinColumn(name = "shop_id")
    private LoginDetailsShopkeer shop;
    @ManyToOne(optional = false)
    private Category category;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(length = 1000)
    private String description;
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;
    private int stock;
    private boolean active = true;
    private boolean deleted;
    @ManyToOne(fetch = FetchType.LAZY)
    private StoredImage image;

    /** Derived from the image reference, so there is no has_image column. */
    public boolean isHasImage() {
        return image != null;
    }
}
