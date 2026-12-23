package com.retailconnect.controller;

import java.util.List;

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

@Controller
@RequestMapping("/shopkeeper")
@RequiredArgsConstructor
public class ShopkeeperController {
    private final ShopService shopService;
    private final ProductService productService;
    private final OrderService orderService;
    private final PaymentService paymentService;

    @GetMapping("/home")
    public String home(@AuthenticationPrincipal AuthUser user, Model model) {
        model.addAttribute("shop", shopService.get(user.id()));
        model.addAttribute("summary", orderService.salesSummary(user.id()));
        return "shop/shopkeeper-home";
    }

    @PostMapping("/shop")
    public String updateShop(@AuthenticationPrincipal AuthUser user, @RequestParam String shopName,
            @RequestParam String shopAddress, @RequestParam Double latitude, @RequestParam Double longitude,
            RedirectAttributes ra) {
        shopService.updateShop(user.id(), shopName, shopAddress, latitude, longitude);
        ra.addFlashAttribute("successMessage", "Shop details saved.");
        return "redirect:/shopkeeper/home";
    }

    @PostMapping("/delivery")
    public String updateDelivery(@AuthenticationPrincipal AuthUser user, @RequestParam Double deliveryRadiusKm,
            @RequestParam BigDecimal deliveryFee, @RequestParam List<BigDecimal> maximumOrderValue,
            @RequestParam List<BigDecimal> slabFee, RedirectAttributes ra) {
        shopService.updateDelivery(user.id(), deliveryRadiusKm, deliveryFee, maximumOrderValue, slabFee);
        ra.addFlashAttribute("successMessage", "Delivery settings saved.");
        return "redirect:/shopkeeper/home";
    }

    @GetMapping("/products")
    public String products(@AuthenticationPrincipal AuthUser user,
            @RequestParam(required = false) Long edit, Model model) {
        model.addAttribute("products", productService.forShop(user.id()));
        model.addAttribute("categories", productService.categories());
        model.addAttribute("editing", edit == null ? null : productService.owned(user.id(), edit));
        return "shop/products";
    }

    @PostMapping("/products")
    public String save(@AuthenticationPrincipal AuthUser user, @RequestParam(required = false) Long id,
            @Valid @ModelAttribute ProductForm productForm, BindingResult errors,
            @RequestParam(required = false) MultipartFile image, RedirectAttributes ra) {
        if (errors.hasErrors()) {
            var e = errors.getFieldErrors().get(0);
            ra.addFlashAttribute("errorMessage", e.getField() + ": " + e.getDefaultMessage());
        } else {
            productService.save(user.id(), id, productForm, image);
            ra.addFlashAttribute("successMessage", "Product saved.");
        }
        return "redirect:/shopkeeper/products";
    }

    @PostMapping("/products/{id}/delete")
    public String delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        productService.delete(user.id(), id);
        return "redirect:/shopkeeper/products";
    }

    @PostMapping("/orders/{id}/status")
    public String status(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, @RequestParam OrderStatus next) {
        orderService.changeStatus(user, id, next);
        paymentService.processRefund(user, id);
        return "redirect:/orders/" + id;
    }

    @PostMapping("/orders/{id}/image")
    public String image(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, @RequestParam MultipartFile image) {
        orderService.uploadDeliveryImage(user, id, image);
        return "redirect:/orders/" + id;
    }
}
