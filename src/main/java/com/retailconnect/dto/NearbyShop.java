package com.retailconnect.dto;

import java.math.BigDecimal;

public record NearbyShop(Long id, String name, String address, double distanceKm, BigDecimal deliveryFee) {}
