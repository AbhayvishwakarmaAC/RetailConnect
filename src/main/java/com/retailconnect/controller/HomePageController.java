package com.retailconnect.controller;

import java.math.BigDecimal;

import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.retailconnect.dto.*;
import com.retailconnect.entity.*;
import com.retailconnect.enums.*;
import com.retailconnect.exception.ResourceNotFoundException;
import com.retailconnect.repository.*;
import com.retailconnect.security.*;
import com.retailconnect.service.impl.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Customer pages. */
@Controller
@RequestMapping("/customer")
@RequiredArgsConstructor
public class HomePageController {
    private final ShopService shopService;
    private final ProductService productService;
    private final CartService cartService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final ComplaintService complaintService;

    @GetMapping("/home")
    public String home(@AuthenticationPrincipal AuthUser user, @RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) Long category, @RequestParam(required = false) Long shop,
            @RequestParam(defaultValue = "name") String sort, Model model) {
        LoginDetails customer = shopService.customer(user.id());
        var shops = shopService.nearby(customer.getLatitude(), customer.getLongitude());
        var ids = shops.stream().map(NearbyShop::id).filter(id -> shop == null || id.equals(shop)).toList();
        model.addAttribute("customer", customer);
        model.addAttribute("shops", shops);
        model.addAttribute("products", productService.search(ids, q, category, sort));
        model.addAttribute("categories", productService.categories());
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("shop", shop);
        model.addAttribute("sort", sort);
        return "customer/customer-home";
    }

    @PostMapping("/location")
    public String location(@AuthenticationPrincipal AuthUser user, @RequestParam Double latitude, @RequestParam Double longitude) {
        shopService.saveCustomerLocation(user.id(), latitude, longitude);
        return "redirect:/customer/home";
    }

    @GetMapping("/product/{id}")
    public String product(@PathVariable Long id, Model model) {
        Product p = productService.get(id);
        if (!p.isActive()) throw new ResourceNotFoundException("Product not available");
        model.addAttribute("p", p);
        return "customer/product";
    }

    @GetMapping("/cart")
    public String cart(@AuthenticationPrincipal AuthUser user, Model model) {
        var items = cartService.items(user.id());
        model.addAttribute("items", items);
        model.addAttribute("total", cartService.total(items));
        model.addAttribute("deliveryFee", items.isEmpty() ? BigDecimal.ZERO
                : shopService.deliveryFee(items.get(0).getProduct().getShop(), cartService.total(items)));
        model.addAttribute("onlineEnabled", paymentService.enabled());
        return "customer/cart";
    }

    @PostMapping("/cart/add")
    public String add(@AuthenticationPrincipal AuthUser user, @RequestParam Long productId,
            @RequestParam(defaultValue = "1") int quantity, RedirectAttributes ra) {
        cartService.add(user.id(), productId, quantity);
        ra.addFlashAttribute("successMessage", "Added to cart.");
        return "redirect:/customer/cart";
    }

    @PostMapping("/cart/update")
    public String update(@AuthenticationPrincipal AuthUser user, @RequestParam Long itemId, @RequestParam int quantity) {
        cartService.update(user.id(), itemId, quantity);
        return "redirect:/customer/cart";
    }

    @PostMapping("/checkout")
    public String checkout(@AuthenticationPrincipal AuthUser user, @RequestParam String address, @RequestParam PaymentMethod method) {
        if (method == PaymentMethod.ONLINE && !paymentService.enabled()) method = PaymentMethod.COD;
        Long id = orderService.checkout(user.id(), address, method);
        return method == PaymentMethod.ONLINE ? "redirect:/customer/pay/" + id : "redirect:/orders/" + id;
    }

    @GetMapping("/pay/{id}")
    public String pay(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, Model model) {
        paymentService.createGatewayOrder(user, id);
        model.addAttribute("payment", paymentService.forOrder(id));
        model.addAttribute("keyId", paymentService.keyId());
        model.addAttribute("orderId", id);
        return "customer/pay";
    }

    @PostMapping("/payment/verify")
    public String verify(@AuthenticationPrincipal AuthUser user, @RequestParam("razorpay_order_id") String rzpOrderId,
            @RequestParam("razorpay_payment_id") String paymentId, @RequestParam("razorpay_signature") String signature) {
        Long id = paymentService.verify(user, rzpOrderId, paymentId, signature);
        paymentService.processRefund(user, id); // only acts if a refund is due
        return "redirect:/orders/" + id;
    }

    @PostMapping("/payment/failed")
    public String failed(@AuthenticationPrincipal AuthUser user, @RequestParam Long orderId,
            @RequestParam String reason, RedirectAttributes ra) {
        paymentService.recordFailure(user, orderId, reason);
        ra.addFlashAttribute("errorMessage", "Payment failed. You can try again.");
        return "redirect:/orders/" + orderId;
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        orderService.changeStatus(user, id, OrderStatus.CANCELLED);
        paymentService.processRefund(user, id);
        return "redirect:/orders/" + id;
    }

    @PostMapping("/orders/{id}/complaint")
    public String complaint(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
            @RequestParam(required = false) Long productId, @RequestParam ComplaintCategory category,
            @RequestParam String description, @RequestParam MultipartFile image) {
        return "redirect:/complaints/" + complaintService.raise(user, id, productId, category, description, image);
    }

    @GetMapping("/payments")
    public String payments(@AuthenticationPrincipal AuthUser user, Model model) {
        model.addAttribute("payments", paymentService.history(user.id()));
        return "customer/payments";
    }
}
