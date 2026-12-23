package com.retailconnect.entity;

import java.util.ArrayList;

import java.math.BigDecimal;

import java.time.LocalDateTime;
import java.util.List;

import com.retailconnect.enums.VerificationStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Table(name = "shopkeeper_verification")
public class LoginDetailsShopkeer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String shopName;
    
    
    private String shopAddress;
    
    @NonNull
	@Enumerated(EnumType.STRING)
	private VerificationStatus status = VerificationStatus.PENDING;;

	private LocalDateTime verifiedAt;
	
	@OneToOne
	@JoinColumn(name = "user_id", unique = true)
	@MapsId
	private LoginDetails user;
	


    private String verificationMessage;

    private Double latitude;
    private Double longitude;
    private Double deliveryRadiusKm;

    @Column(precision = 10, scale = 2)
    private BigDecimal deliveryFee;

    public BigDecimal getDeliveryFee() {
        return deliveryFee == null ? BigDecimal.ZERO : deliveryFee;
    }

    @OneToMany(mappedBy = "shop", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("maximumOrderValue ASC")
    private List<DeliveryFeeRule> deliveryFeeRules = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    private StoredImage image;
}