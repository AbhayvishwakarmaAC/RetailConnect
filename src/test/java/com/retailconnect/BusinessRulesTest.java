package com.retailconnect;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import com.retailconnect.enums.OrderStatus;
import com.retailconnect.util.GeoUtil;
import com.retailconnect.util.SignatureUtil;

class BusinessRulesTest {
    @Test
    void distance() {
        assertEquals(120, GeoUtil.distanceKm(19.0760, 72.8777, 18.5204, 73.8567), 5);
    }

    @Test
    void transitions() {
        assertTrue(OrderStatus.PENDING.canMoveTo(OrderStatus.ACCEPTED));
        assertFalse(OrderStatus.PENDING.canMoveTo(OrderStatus.DELIVERED));
    }

    @Test
    void wrongSignature() {
        assertFalse(SignatureUtil.matches(SignatureUtil.hmacSha256("a|b", "secret"), "bad"));
    }
}
