package com.retailconnect.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record ProductForm(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 1000) String description,
        @NotNull Long categoryId,
        @NotNull @DecimalMin("1.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @NotNull @Min(0) Integer stock,
        boolean active) {}
