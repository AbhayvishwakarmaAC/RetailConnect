package com.retailconnect.service.impl;

import org.hibernate.Hibernate;

import java.util.List;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.retailconnect.dto.*;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import com.retailconnect.exception.*;
import com.retailconnect.repository.*;
import com.retailconnect.security.AuthUser;
import com.retailconnect.util.*;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ShopService {
    private final ShopKeeperRepository shops;
    private final UserRepository users;

    public LoginDetailsShopkeer get(Long shopId) {
        LoginDetailsShopkeer shop = shops.findById(shopId).orElseThrow(() -> new ResourceNotFoundException("Shop not found"));
        // the slabs are LAZY and pages are rendered after the session closes (open-in-view=false)
        Hibernate.initialize(shop.getDeliveryFeeRules());
        return shop;
    }

    /** Distance to the shop, or a rule error if the point is outside its delivery radius. */
    public double requireInRange(LoginDetailsShopkeer shop, Double lat, Double lon) {
        if (!GeoUtil.valid(lat, lon)) throw new BusinessException("Set your location first.");
        Double distance = distanceIfInRange(shop, lat, lon);
        if (distance == null) throw new BusinessException(shop.getShopName() + " does not deliver to your location.");
        return distance;
    }

    private Double distanceIfInRange(LoginDetailsShopkeer shop, double lat, double lon) {
        if (shop.getStatus() != VerificationStatus.APPROVED || !shop.getUser().isActive()
                || !GeoUtil.valid(shop.getLatitude(), shop.getLongitude()) || shop.getDeliveryRadiusKm() == null) return null;
        double d = GeoUtil.distanceKm(lat, lon, shop.getLatitude(), shop.getLongitude());
        return d <= shop.getDeliveryRadiusKm() ? d : null;
    }

    public List<NearbyShop> nearby(Double lat, Double lon) {
        if (!GeoUtil.valid(lat, lon)) return List.of();
        List<NearbyShop> result = new ArrayList<>();
        for (LoginDetailsShopkeer s : shops.findByStatus(VerificationStatus.APPROVED)) {
            Double d = distanceIfInRange(s, lat, lon);
            if (d != null) result.add(new NearbyShop(s.getId(), s.getShopName(), s.getShopAddress(), d, s.getDeliveryFee()));
        }
        result.sort(Comparator.comparingDouble(NearbyShop::distanceKm));
        return result;
    }

    @Transactional
    public void saveCustomerLocation(Long userId, Double lat, Double lon) {
        if (!GeoUtil.valid(lat, lon)) throw new BusinessException("Enter a valid latitude and longitude.");
        LoginDetails user = users.findById(userId).orElseThrow();
        user.setLatitude(lat);
        user.setLongitude(lon);
    }

    public BigDecimal deliveryFee(LoginDetailsShopkeer detached, BigDecimal orderValue) {
        // reload in this session: the caller's object may come from a closed one (cart page)
        LoginDetailsShopkeer shop = get(detached.getId());
        if (shop.getDeliveryFeeRules() == null || shop.getDeliveryFeeRules().isEmpty()) return shop.getDeliveryFee();
        return shop.getDeliveryFeeRules().stream()
                .filter(r -> orderValue.compareTo(r.getMaximumOrderValue()) <= 0)
                .findFirst().map(DeliveryFeeRule::getFee)
                .orElse(BigDecimal.ZERO);
    }

    public LoginDetails customer(Long userId) {
        return users.findById(userId).orElseThrow();
    }

    @Transactional
    public void updateShop(Long shopId, String name, String address, Double lat, Double lon) {
        if (name.isBlank() || address.isBlank() || !GeoUtil.valid(lat, lon)) {
            throw new BusinessException("Enter name, address and valid coordinates.");
        }
        LoginDetailsShopkeer shop = get(shopId);
        shop.setShopName(name);
        shop.setShopAddress(address);
        shop.setLatitude(lat);
        shop.setLongitude(lon);
    }

    @Transactional
    public void updateDelivery(Long shopId, Double radius, BigDecimal fee, List<BigDecimal> maximums, List<BigDecimal> fees) {
        if (radius == null || !(radius > 0 && radius <= 100)) {
            throw new BusinessException("Enter a delivery radius above 0 and up to 100 km.");
        }
        if (fee == null || fee.signum() < 0 || fee.scale() > 2 || fee.compareTo(new BigDecimal("10000")) > 0) {
            throw new BusinessException("Enter a delivery fee from 0 to 10000, with at most 2 decimals.");
        }
        LoginDetailsShopkeer shop = get(shopId);
        if (maximums == null || fees == null || maximums.size() != fees.size() || maximums.isEmpty() || maximums.size() > 10)
            throw new BusinessException("Add between 1 and 10 delivery fee slabs.");
        BigDecimal previous = BigDecimal.ZERO;
        for (int i = 0; i < maximums.size(); i++) {
            BigDecimal max = maximums.get(i), amount = fees.get(i);
            if (max == null || amount == null || max.compareTo(previous) <= 0 || amount.signum() < 0 || amount.compareTo(new BigDecimal("10000")) > 0)
                throw new BusinessException("Enter increasing order limits and valid non-negative fees.");
            previous = max;
        }
        shop.getDeliveryFeeRules().clear();
        for (int i = 0; i < maximums.size(); i++) {
            DeliveryFeeRule rule = new DeliveryFeeRule();
            rule.setShop(shop); rule.setMaximumOrderValue(maximums.get(i)); rule.setFee(fees.get(i));
            shop.getDeliveryFeeRules().add(rule);
        }
        shop.setDeliveryRadiusKm(radius);
        shop.setDeliveryFee(fee);
    }
}
