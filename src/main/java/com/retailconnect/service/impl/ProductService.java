package com.retailconnect.service.impl;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.Sort;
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
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ShopKeeperRepository shops;
    private final ImageService imageService;

    public List<Category> categories() {
        return categories.findAllByOrderByName();
    }

    public List<Product> forShop(Long shopId) {
        return products.findByShopIdAndDeletedFalseOrderByIdDesc(shopId);
    }

    public List<Product> all() {
        return products.findByDeletedFalseOrderByIdDesc();
    }

    public List<Product> search(Collection<Long> shopIds, String q, Long categoryId, String sort) {
        if (shopIds.isEmpty()) {
            return List.of();
        }

        Sort order = switch (sort) {
            case "priceAsc" -> Sort.by("price").ascending();
            case "priceDesc" -> Sort.by("price").descending();
            default -> Sort.by("name").ascending();
        };

        return products.search(shopIds, q.trim(), categoryId, order);
    }

    public Product get(Long id) {
        return products.findById(id).filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    /** Includes soft-deleted products, so old orders still show their photo. */
    public Product getForImage(Long id) {
        return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    /** Ownership check: another shop's product is reported as not found. */
    public Product owned(Long shopId, Long productId) {
        Product p = get(productId);
        if (!p.getShop().getId().equals(shopId)) throw new ResourceNotFoundException("Product not found");
        return p;
    }

    @Transactional
    public void save(Long shopId, Long productId, ProductForm form, MultipartFile image) {
        Product p = productId == null ? new Product() : owned(shopId, productId);
        if (productId == null) p.setShop(shops.findById(shopId).orElseThrow());
        p.setName(form.name().trim());
        p.setDescription(form.description());
        p.setCategory(categories.findById(form.categoryId()).orElseThrow(() -> new BusinessException("Choose a category.")));
        p.setPrice(form.price());
        p.setStock(form.stock());
        p.setActive(form.active());
        if (image != null && !image.isEmpty()) {
            p.setImage(imageService.saveCompressed(image));
        }
        products.save(p);
    }

    /** Admin moderation. */
    @Transactional
    public void toggleActive(Long productId) {
        Product p = get(productId);
        p.setActive(!p.isActive());
    }

    /** Soft delete, so old orders still show the product. */
    @Transactional
    public void delete(Long shopId, Long productId) {
        Product p = owned(shopId, productId);
        p.setDeleted(true);
        p.setActive(false);
    }
    
    
    
 // Convert Product Entity into ProductRESTDTO
    private ProductRESTDTO convertToDTO(Product p) {
        return new ProductRESTDTO(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStock(),
                p.isActive()
        );
    }

    // Get all non-deleted products without pagination
    public List<ProductRESTDTO> getAllProducts() {

        return products.findByDeletedFalseOrderByIdDesc()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    // Get one product by ID For REST API
    public ProductRESTDTO getProduct(Long id) {

        Product p = get(id);

        return convertToDTO(p);
    }
}
