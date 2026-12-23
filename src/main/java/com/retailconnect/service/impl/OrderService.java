package com.retailconnect.service.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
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
public class OrderService {
    private final CustomerOrderRepository orders;
    private final OrderItemRepository orderItems;
    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final PaymentRepository payments;
    private final DeliveryImageRepository deliveryImages;
    private final UserRepository users;
    private final ShopService shopService;
    private final ImageService imageService;

    /** COD reduces stock now. Online orders reduce stock only after the payment is verified. */
    @Transactional
    public Long checkout(Long customerId, String address, PaymentMethod method) {
        List<CartItem> cart = cartItems.findByCartCustomerIdOrderById(customerId);
        if (cart.isEmpty()) throw new BusinessException("Your cart is empty.");
        if (address.isBlank() || address.length() > 500) throw new BusinessException("Enter a delivery address.");
        LoginDetails customer = users.findById(customerId).orElseThrow();
        LoginDetailsShopkeer shop = cart.get(0).getProduct().getShop();
        double distance = shopService.requireInRange(shop, customer.getLatitude(), customer.getLongitude());

        for (CartItem i : cart) {
            Product p = i.getProduct();
            if (!p.isActive() || p.isDeleted() || i.getQuantity() > p.getStock()) {
                throw new BusinessException(p.getName() + " is no longer available in that quantity.");
            }
        }
        CustomerOrder order = new CustomerOrder();
        order.setCustomer(customer);
        order.setShop(shop);
        order.setDeliveryAddress(address);
        order.setDistanceKm(distance);
        BigDecimal itemTotal = cart.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setDeliveryFee(shopService.deliveryFee(shop, itemTotal));
        order.setStatus(method == PaymentMethod.COD ? OrderStatus.PENDING : OrderStatus.AWAITING_PAYMENT);
        orders.save(order);
        for (CartItem i : cart) {
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(i.getProduct());
            item.setProductName(i.getProduct().getName());
            item.setUnitPrice(i.getProduct().getPrice());
            item.setQuantity(i.getQuantity());
            orderItems.save(item);
        }
        if (method == PaymentMethod.COD && !reduceStock(order)) {
            throw new BusinessException("Stock changed. Please review your cart."); // rolls everything back
        }
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setMethod(method);
        payment.setStatus(method == PaymentMethod.COD ? PaymentStatus.COD_PENDING : PaymentStatus.CREATED);
        payments.save(payment);
        cartItems.deleteAll(cart);
        return order.getId();
    }

    /**
     * All-or-nothing stock reduction. Items are locked in product id order to avoid deadlocks.
     * On shortage, items already reduced are put back and false is returned.
     */
    public boolean reduceStock(CustomerOrder order) {
        List<OrderItem> items = orderItems.findByOrderIdOrderByProductId(order.getId());
        for (int n = 0; n < items.size(); n++) {
            if (products.reduceStock(items.get(n).getProduct().getId(), items.get(n).getQuantity()) == 0) {
                items.subList(0, n).forEach(i -> products.restoreStock(i.getProduct().getId(), i.getQuantity()));
                return false;
            }
        }
        order.setStockReduced(true);
        return true;
    }

    public CustomerOrder get(AuthUser user, Long id) {
        return checkAccess(user, orders.findById(id).orElseThrow(() -> new ResourceNotFoundException("Order not found")));
    }

    /** Customers see their own orders, shopkeepers their shop's, admin everything. */
    private CustomerOrder checkAccess(AuthUser user, CustomerOrder o) {
        boolean allowed = switch (user.role()) {
            case ADMIN -> true;
            case CUSTOMER -> o.getCustomer().getId().equals(user.id());
            case SHOPKEEPER -> o.getShop().getId().equals(user.id());
        };
        if (!allowed) throw new ResourceNotFoundException("Order not found");
        return o;
    }

    public List<OrderItem> items(Long orderId) {
        return orderItems.findByOrderIdOrderByProductId(orderId);
    }

    public boolean hasDeliveryImage(Long orderId) {
        return deliveryImages.existsByOrderId(orderId);
    }

    public List<CustomerOrder> list(AuthUser user) {
        return switch (user.role()) {
            case ADMIN -> {
                List<CustomerOrder> allOrders = orders.findAll();
                allOrders.sort((first, second) -> second.getId().compareTo(first.getId()));
                yield allOrders;
            }
            case CUSTOMER -> orders.findByCustomerIdOrderByIdDesc(user.id());
            case SHOPKEEPER -> orders.findByShopIdAndStatusNotOrderByIdDesc(user.id(), OrderStatus.AWAITING_PAYMENT);
        };
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void changeStatus(AuthUser user, Long orderId, OrderStatus next) {
        CustomerOrder order = lock(user, orderId);
        // who may request which status
        boolean roleOk = user.role() == Role.CUSTOMER
                ? next == OrderStatus.CANCELLED
                : user.role() == Role.SHOPKEEPER && next != OrderStatus.CANCELLED && next != OrderStatus.PENDING;
        if (!roleOk || !order.getStatus().canMoveTo(next)) {
            throw new BusinessException("Order cannot move from " + order.getStatus() + " to " + next + ".");
        }
        if ((next == OrderStatus.DISPATCHED || next == OrderStatus.DELIVERED) && !deliveryImages.existsByOrderId(orderId)) {
            throw new BusinessException("Upload the pre-delivery image first.");
        }
        order.setStatus(next);
        Payment payment = payments.findByOrderId(orderId).orElseThrow();
        if (next == OrderStatus.REJECTED || next == OrderStatus.CANCELLED) {
            if (order.isStockReduced()) {
                items(orderId).forEach(i -> products.restoreStock(i.getProduct().getId(), i.getQuantity()));
                order.setStockReduced(false);
            }
            payment.setStatus(payment.getStatus() == PaymentStatus.PAID ? PaymentStatus.REFUND_PENDING : PaymentStatus.VOID);
        }
        if (next == OrderStatus.DELIVERED && payment.getStatus() == PaymentStatus.COD_PENDING) {
            payment.setStatus(PaymentStatus.COD_COLLECTED);
            payment.setPaidAt(LocalDateTime.now());
        }
    }

    public CustomerOrder lock(AuthUser user, Long orderId) {
        return checkAccess(user, orders.lockById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order not found")));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void uploadDeliveryImage(AuthUser user, Long orderId, MultipartFile file) {
        CustomerOrder order = lock(user, orderId);
        if (order.getStatus() != OrderStatus.PREPARING && order.getStatus() != OrderStatus.READY_FOR_DELIVERY) {
            throw new BusinessException("The image can be uploaded while preparing or before dispatch.");
        }
        DeliveryImage image = deliveryImages.findByOrderId(orderId).orElseGet(DeliveryImage::new);
        image.setOrder(order);
        image.setImage(imageService.saveCompressed(file));
        image.setUploadedBy(users.findById(user.id()).orElseThrow());
        image.setUploadedAt(LocalDateTime.now());
        deliveryImages.save(image);
    }

    public DeliveryImage deliveryImage(Long orderId) {
        return deliveryImages.findByOrderId(orderId).orElse(null);
    }

    public Map<String, Object> salesSummary(Long shopId) {
        return Map.of("sales", orders.deliveredItemSales(shopId, OrderStatus.DELIVERED).add(orders.deliveredFees(shopId, OrderStatus.DELIVERED)),
                "delivered", orders.countByShopIdAndStatus(shopId, OrderStatus.DELIVERED),
                "pending", orders.countByShopIdAndStatus(shopId, OrderStatus.PENDING));
    }
}
