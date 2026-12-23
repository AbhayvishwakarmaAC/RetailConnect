package com.retailconnect.service.impl;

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
public class CartService {
    private final CartRepository carts;
    private final CartItemRepository items;
    private final ProductService productService;
    private final ShopService shopService;
    private final UserRepository users;

    public List<CartItem> items(Long customerId) {
        return items.findByCartCustomerIdOrderById(customerId);
    }

    public BigDecimal total(List<CartItem> list) {
        return list.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void add(Long customerId, Long productId, int quantity) {
        Product product = productService.get(productId);
        LoginDetails customer = users.findById(customerId).orElseThrow();
        shopService.requireInRange(product.getShop(), customer.getLatitude(), customer.getLongitude());

        List<CartItem> current = items(customerId);
        // one order goes to one shop, so the cart holds one shop's products
        if (!current.isEmpty() && !current.get(0).getProduct().getShop().getId().equals(product.getShop().getId())) {
            throw new BusinessException("Your cart has items from another shop. Empty it first.");
        }
        Cart cart = carts.findByCustomerId(customerId).orElseGet(() -> {
            Cart c = new Cart();
            c.setCustomer(customer);
            return carts.save(c);
        });
        CartItem item = items.findByCartIdAndProductId(cart.getId(), productId).orElseGet(() -> {
            CartItem i = new CartItem();
            i.setCart(cart);
            i.setProduct(product);
            return i;
        });
        setQuantity(item, item.getQuantity() + quantity);
        items.save(item);
    }

    @Transactional
    public void update(Long customerId, Long itemId, int quantity) {
        CartItem item = items.findById(itemId)
                .filter(i -> i.getCart().getCustomer().getId().equals(customerId))
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        if (quantity <= 0) items.delete(item);
        else setQuantity(item, quantity);
    }

    private void setQuantity(CartItem item, int quantity) {
        Product p = item.getProduct();
        if (!p.isActive() || p.isDeleted()) throw new BusinessException(p.getName() + " is not available.");
        if (quantity < 1 || quantity > p.getStock()) {
            throw new BusinessException("Only " + p.getStock() + " of " + p.getName() + " in stock.");
        }
        item.setQuantity(quantity);
    }
}
