package com.retailconnect.controller;

import org.springframework.transaction.annotation.Transactional;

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

/** Serves the images stored in MySQL, after checking who is asking. */
@Controller
@RequestMapping("/images")
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ImageController {
    private final ProductService productService;
    private final ShopService shopService;
    private final OrderService orderService;
    private final ComplaintService complaintService;
    private final StoredImageRepository images;

    @GetMapping("/product/{id}")
    public ResponseEntity<byte[]> product(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean thumb) {
        return send(productService.getForImage(id).getImage(), thumb);
    }

    @GetMapping("/shop/{id}")
    public ResponseEntity<byte[]> shop(@PathVariable Long id) {
        return send(shopService.get(id).getImage(), false);
    }

    @GetMapping("/delivery/{orderId}")
    public ResponseEntity<byte[]> delivery(@AuthenticationPrincipal AuthUser user, @PathVariable Long orderId) {
        orderService.get(user, orderId);
        DeliveryImage d = orderService.deliveryImage(orderId);
        return send(d == null ? null : d.getImage(), false);
    }

    @GetMapping("/complaint/{id}")
    public ResponseEntity<byte[]> complaint(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return send(complaintService.get(user, id).getImage(), false);
    }

    private ResponseEntity<byte[]> send(StoredImage reference, boolean thumb) {
        if (reference == null) return ResponseEntity.notFound().build();
        StoredImage image = images.findById(reference.getId()).orElseThrow(); // loads the bytes
        boolean small = thumb && image.getThumbnail() != null;
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(small ? "image/jpeg" : image.getContentType()))
                .body(small ? image.getThumbnail() : image.getData());
    }
}
