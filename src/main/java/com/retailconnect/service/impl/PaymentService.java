package com.retailconnect.service.impl;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.web.client.RestClientException;

import org.springframework.http.client.SimpleClientHttpRequestFactory;

import org.springframework.web.client.RestClient;

import com.retailconnect.exception.ResourceNotFoundException;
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

/** Razorpay through its REST API. Signatures are always verified here, on the server. */
@Service
@Transactional(readOnly = true)
public class PaymentService {
    private final PaymentRepository payments;
    private final OrderService orderService;
    private final String keyId;
    private final String keySecret;
    private final RestClient razorpay;

    public PaymentService(PaymentRepository payments, OrderService orderService,
            @Value("${app.razorpay.key-id}") String keyId,
            @Value("${app.razorpay.key-secret}") String keySecret) {
        this.payments = payments;
        this.orderService = orderService;
        this.keyId = keyId;
        this.keySecret = keySecret;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        this.razorpay = RestClient.builder()
                .requestFactory(factory)
                .baseUrl("https://api.razorpay.com/v1")
                .defaultHeaders(h -> h.setBasicAuth(keyId, keySecret))
                .build();
    }

    public boolean enabled() {
        return !keyId.isBlank() && !keySecret.isBlank();
    }

    public String keyId() {
        return keyId;
    }

    public Payment forOrder(Long orderId) {
        return payments.findByOrderId(orderId).orElseThrow(
                () -> new ResourceNotFoundException("Payment not found for this order"));
    }

    public List<Payment> history(Long customerId) {
        return payments.findByOrderCustomerIdOrderByIdDesc(customerId);
    }

    /** Creates the Razorpay order once; calling again reuses it. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void createGatewayOrder(AuthUser user, Long orderId) {
        CustomerOrder order = orderService.lock(user, orderId);
        Payment payment = forOrder(orderId);
        if (!enabled()) throw new BusinessException("Online payment is not configured.");
        if (order.getStatus() != OrderStatus.AWAITING_PAYMENT) throw new BusinessException("This order does not need payment.");
        if (payment.getRazorpayOrderId() != null) return;
        Map<?, ?> response = razorpay.post().uri("/orders")
                .body(Map.of("amount", paise(payment), "currency", "INR", "receipt", "order_" + orderId, "payment_capture", 1))
                .retrieve().body(Map.class);
        payment.setRazorpayOrderId((String) response.get("id"));
    }

    /** Safe to call twice with the same data: the second call changes nothing. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long verify(AuthUser user, String rzpOrderId, String rzpPaymentId, String signature) {
        Long orderId = payments.orderIdFor(rzpOrderId).orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        CustomerOrder order = orderService.lock(user, orderId); // lock first, then read the payment
        if (!enabled() || !SignatureUtil.matches(SignatureUtil.hmacSha256(rzpOrderId + "|" + rzpPaymentId, keySecret), signature)) {
            throw new BusinessException("Payment verification failed.");
        }
        Payment payment = forOrder(orderId);
        if (payment.getRazorpayPaymentId() != null) return orderId;
        payment.setRazorpayPaymentId(rzpPaymentId);
        payment.setPaidAt(LocalDateTime.now());
        payment.setFailureReason(null);
        if (order.getStatus() != OrderStatus.AWAITING_PAYMENT) {
            payment.setStatus(PaymentStatus.REFUND_PENDING); // paid after cancelling
        } else if (orderService.reduceStock(order)) {
            payment.setStatus(PaymentStatus.PAID);
            order.setStatus(OrderStatus.PENDING);
        } else {
            payment.setStatus(PaymentStatus.REFUND_PENDING); // sold out while paying
            payment.setFailureReason("Out of stock");
            order.setStatus(OrderStatus.CANCELLED);
        }
        return orderId;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void recordFailure(AuthUser user, Long orderId, String reason) {
        orderService.lock(user, orderId);
        Payment p = forOrder(orderId);
        if (p.getStatus() == PaymentStatus.CREATED || p.getStatus() == PaymentStatus.FAILED) {
            p.setStatus(PaymentStatus.FAILED);
            p.setFailureReason(reason.substring(0, Math.min(reason.length(), 250)));
        }
    }

    /** Runs after a reject/cancel has been saved. If Razorpay fails it stays REFUND_PENDING for admin retry. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void processRefund(AuthUser user, Long orderId) {
        orderService.lock(user, orderId);
        Payment p = forOrder(orderId);
        if (p.getStatus() != PaymentStatus.REFUND_PENDING || !enabled()) return;
        try {
            Map<?, ?> response = razorpay.post().uri("/payments/{id}/refund", p.getRazorpayPaymentId())
                    .body(Map.of("amount", paise(p))).retrieve().body(Map.class);
            p.setRefundId((String) response.get("id"));
            p.setStatus(PaymentStatus.REFUNDED);
            p.setRefundedAt(LocalDateTime.now());
        } catch (RestClientException e) {
            p.setFailureReason("Refund failed, admin will retry");
        }
    }

    private long paise(Payment p) {
        return p.getAmount().movePointRight(2).longValueExact();
    }
}
