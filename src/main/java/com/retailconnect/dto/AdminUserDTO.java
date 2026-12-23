package com.retailconnect.dto;

import com.retailconnect.enums.Role;

public record AdminUserDTO(
		Long userId,
        String fullName,
        String email,
        String phone,
        Role role,
        boolean isActive
		) {

}
