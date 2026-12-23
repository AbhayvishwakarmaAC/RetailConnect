package com.retailconnect.entity;

import com.retailconnect.enums.Role;

import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name="login_details")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@ToString(exclude = "password")
@AttributeOverride(name = "id",column = @Column(name = "user_id"))

public class LoginDetails extends BaseEntity {
	
	@NonNull
	@Column(nullable = false, length = 50)
	private String fullName;

	@NonNull
	@Column(nullable = false, unique = true, length = 100)
	private String email;
	
	@NonNull
	@Column(nullable = false)
	private String password;
	
	@NonNull
	@Column(nullable = false)
	private String phone;
	
	@NonNull
	@Enumerated(EnumType.STRING)
	private Role role;
	
	@Column(name = "is_active", nullable = false)
	private boolean isActive = true;//for soft delete operation

	// Increased on logout; older JWTs stop working
	private int tokenVersion;

	// Customer's last shared location
	private Double latitude;
	private Double longitude;

	@OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
	private LoginDetailsShopkeer shopKeeper;
	
	

}
