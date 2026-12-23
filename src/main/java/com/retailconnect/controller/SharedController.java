package com.retailconnect.controller;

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
import com.retailconnect.exception.BusinessException;
import com.retailconnect.repository.*;
import com.retailconnect.security.*;
import com.retailconnect.service.impl.*;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Pages used by all three roles; services check ownership. */
@Controller
@RequiredArgsConstructor
public class SharedController {
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final ProductService productService;
    private final ComplaintService complaintService;
    private final JwtService jwtService;
    private final UserRepository users;
    private final CategoryRepository categories;

    @GetMapping("/admin/categories")
    public String categories(Model model) {
        model.addAttribute("categories", productService.categories());
        return "admin/categories";
    }

    @PostMapping("/admin/categories")
    public String addCategory(@RequestParam String name, RedirectAttributes ra) {
        if (name.isBlank() || name.trim().length() > 60) {
            throw new BusinessException("Enter a category name up to 60 characters.");
        }
        Category c = new Category();
        c.setName(name.trim());
        categories.save(c);
        ra.addFlashAttribute("successMessage", "Category added.");
        return "redirect:/admin/categories";
    }

    @PostMapping("/admin/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id) {
        categories.deleteById(id); // the database refuses if products use it
        return "redirect:/admin/categories";
    }

    @GetMapping("/orders")
    public String orders(@AuthenticationPrincipal AuthUser user, Model model) {
        model.addAttribute("orders", orderService.list(user));
        return "order/list";
    }

    @GetMapping("/orders/{id}")
    public String order(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, Model model) {
        model.addAttribute("order", orderService.get(user, id));
        model.addAttribute("items", orderService.items(id));
        model.addAttribute("payment", paymentService.forOrder(id));
        model.addAttribute("delivery", orderService.deliveryImage(id));
        model.addAttribute("categories", ComplaintCategory.values());
        return "order/detail";
    }

    @GetMapping("/admin/products")
    public String adminProducts(Model model) {
        model.addAttribute("products", productService.all());
        return "admin/products";
    }

    @PostMapping("/admin/products/{id}/toggle")
    public String toggleProduct(@PathVariable Long id) {
        productService.toggleActive(id);
        return "redirect:/admin/products";
    }

    @PostMapping("/admin/orders/{id}/refund")
    public String retryRefund(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        paymentService.processRefund(user, id);
        return "redirect:/orders/" + id;
    }

    @GetMapping("/complaints")
    public String complaints(@AuthenticationPrincipal AuthUser user, Model model) {
        model.addAttribute("complaints", complaintService.list(user));
        return "complaint/list";
    }

    @GetMapping("/complaints/{id}")
    public String complaint(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, Model model) {
        model.addAttribute("c", complaintService.get(user, id));
        model.addAttribute("history", complaintService.history(user, id));
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("audiences", Audience.values());
        return "complaint/detail";
    }

    @PostMapping("/complaints/{id}/reply")
    public String reply(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, @RequestParam String message,
            @RequestParam(required = false) Audience audience, @RequestParam(required = false) ComplaintStatus status) {
        complaintService.reply(user, id, message, audience, status);
        return "redirect:/complaints/" + id;
    }

    @PostMapping("/complaints/{id}/delete")
    public String deleteComplaint(@AuthenticationPrincipal AuthUser user, @PathVariable Long id, RedirectAttributes ra) {
        complaintService.deleteResolved(user, id);
        ra.addFlashAttribute("successMessage", "Resolved complaint deleted.");
        return "redirect:/complaints";
    }

    /** Increasing the token version makes every token issued so far invalid. */
    @RequestMapping(value = "/logout", method = { RequestMethod.GET, RequestMethod.POST })
    public String logout(@AuthenticationPrincipal AuthUser user, HttpServletResponse response) {
        if (user != null) {
            users.findById(user.id()).ifPresent(u -> {
                u.setTokenVersion(u.getTokenVersion() + 1);
                users.save(u);
            });
        }
        response.addHeader(HttpHeaders.SET_COOKIE, jwtService.logoutCookie().toString());
        return "redirect:/users/login";
    }
}
