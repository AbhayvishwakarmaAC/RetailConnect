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
public class ComplaintService {
    private final ComplaintRepository complaints;
    private final ComplaintMessageRepository messages;
    private final UserRepository users;
    private final OrderService orderService;
    private final ImageService imageService;

    @Transactional
    public Long raise(AuthUser user, Long orderId, Long productId, ComplaintCategory category,
                      String description, MultipartFile image) {
        CustomerOrder order = orderService.get(user, orderId);
        if (order.getStatus() != OrderStatus.DELIVERED) throw new BusinessException("Only delivered orders can have complaints.");
        if (description.isBlank() || description.length() > 2000) throw new BusinessException("Describe the problem (up to 2000 characters).");
        Complaint c = new Complaint();
        c.setOrder(order);
        if (productId != null) {
            c.setProduct(orderService.items(orderId).stream().map(OrderItem::getProduct)
                    .filter(p -> p.getId().equals(productId)).findFirst()
                    .orElseThrow(() -> new BusinessException("That product is not in this order.")));
        }
        c.setCategory(category);
        c.setDescription(description);
        c.setImage(imageService.saveOriginal(image));
        complaints.save(c);
        addMessage(c, user, Audience.ALL, "Complaint raised");
        return c.getId();
    }

    public List<Complaint> list(AuthUser user) {
        return switch (user.role()) {
            case ADMIN -> complaints.findAllByOrderByIdDesc();
            case CUSTOMER -> complaints.findByOrderCustomerIdOrderByIdDesc(user.id());
            case SHOPKEEPER -> complaints.findByOrderShopIdOrderByIdDesc(user.id());
        };
    }

    public Complaint get(AuthUser user, Long id) {
        Complaint c = complaints.findById(id).orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        orderService.get(user, c.getOrder().getId()); // ownership check
        return c;
    }

    /** History filtered so customer and shopkeeper only see messages meant for them. */
    public List<ComplaintMessage> history(AuthUser user, Long complaintId) {
        return messages.findByComplaintIdOrderById(complaintId).stream()
                .filter(m -> user.role() == Role.ADMIN || m.getAudience() == Audience.ALL
                        || (user.role() == Role.CUSTOMER && m.getAudience() == Audience.ADMIN_CUSTOMER)
                        || (user.role() == Role.SHOPKEEPER && m.getAudience() == Audience.ADMIN_SHOPKEEPER))
                .toList();
    }

    /** Everything goes through the admin: shopkeepers and customers only write to the admin. */
    @Transactional
    public void reply(AuthUser user, Long complaintId, String text, Audience audience, ComplaintStatus status) {
        Complaint c = get(user, complaintId);
        if (text.isBlank() || text.length() > 2000) throw new BusinessException("Enter a message (up to 2000 characters).");
        if (c.getStatus() == ComplaintStatus.CLOSED) throw new BusinessException("This complaint is closed.");
        if (user.role() == Role.ADMIN) {
            if (status != null) c.setStatus(status);
        } else if (user.role() == Role.SHOPKEEPER) {
            audience = Audience.ADMIN_SHOPKEEPER;
            if (c.getStatus() == ComplaintStatus.WAITING_FOR_SHOPKEEPER) c.setStatus(ComplaintStatus.UNDER_REVIEW);
        } else {
            audience = Audience.ADMIN_CUSTOMER;
        }
        addMessage(c, user, audience == null ? Audience.ALL : audience, text);
    }

    @Transactional
    public void deleteResolved(AuthUser user, Long complaintId) {
        if (user.role() != Role.ADMIN) throw new BusinessException("Only admins can delete complaints.");
        Complaint c = complaints.findById(complaintId).orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        if (c.getStatus() != ComplaintStatus.CLOSED) throw new BusinessException("Only resolved (closed) complaints can be deleted.");
        messages.deleteAll(messages.findByComplaintIdOrderById(complaintId));
        complaints.delete(c);
    }

    private void addMessage(Complaint c, AuthUser user, Audience audience, String text) {
        ComplaintMessage m = new ComplaintMessage();
        m.setComplaint(c);
        m.setSender(users.findById(user.id()).orElseThrow());
        m.setAudience(audience);
        m.setMessage(text);
        m.setStatusAfter(c.getStatus());
        m.setSentAt(LocalDateTime.now());
        messages.save(m);
    }
}
