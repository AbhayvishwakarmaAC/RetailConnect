package com.retailconnect.dto;

import java.math.BigDecimal;

public record ProductRESTDTO(
        Long id,
        String name,
        String description,
        BigDecimal price,
        int stock,
        boolean active
) {}