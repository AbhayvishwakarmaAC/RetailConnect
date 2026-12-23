package com.retailconnect.security;

import com.retailconnect.enums.Role;

/** The logged-in user, available in controllers with @AuthenticationPrincipal. */
public record AuthUser(Long id, String name, Role role) {}
