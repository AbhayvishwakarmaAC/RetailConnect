package com.retailconnect.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;

import com.retailconnect.exception.BusinessException;
import com.retailconnect.enums.ComplaintStatus;
import com.retailconnect.enums.OrderStatus;
import com.retailconnect.repository.*;

import com.retailconnect.service.*;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.retailconnect.dto.AdminDashboardDTO;
import com.retailconnect.dto.AdminUserDTO;
import com.retailconnect.entity.LoginDetails;
import com.retailconnect.entity.LoginDetailsShopkeer;
import com.retailconnect.enums.Role;
import com.retailconnect.enums.VerificationStatus;
import com.retailconnect.exception.DuplicateResourceException;
import com.retailconnect.exception.ResourceNotFoundException;
import com.retailconnect.repository.ShopKeeperRepository;
import com.retailconnect.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final ShopKeeperRepository shopKeeperRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductRepository productRepository;
    private final CustomerOrderRepository orderRepository;
    private final ComplaintRepository complaintRepository;

    @Override
    public List<AdminUserDTO> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(user -> new AdminUserDTO(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getPhone(),
                        user.getRole(),
                        user.isActive()
                ))
                .toList();
    }

    @Override
    public AdminDashboardDTO getDashboardData() {

        long totalUsers = userRepository.count();
        

        long activeUsers =
                userRepository.countActiveUsers(Role.CUSTOMER);

        long inactiveUsers =
                userRepository.countInactiveUsers(Role.CUSTOMER);

        long pendingShopkeepers =
                shopKeeperRepository.countShopkeepersByStatus(
                        VerificationStatus.PENDING
                );

        long totalComplaintsOpen = complaintRepository.countByStatusIn(List.of(
                ComplaintStatus.OPEN, ComplaintStatus.UNDER_REVIEW, ComplaintStatus.WAITING_FOR_SHOPKEEPER));

        return new AdminDashboardDTO(
                totalUsers,
                activeUsers,
                inactiveUsers,
                pendingShopkeepers,
                userRepository.countUsersByRole(Role.SHOPKEEPER),
                shopKeeperRepository.countShopkeepersByStatus(VerificationStatus.APPROVED),
                productRepository.countByDeletedFalse(),
                orderRepository.count(),
                orderRepository.countByStatus(OrderStatus.PENDING),
                orderRepository.countByStatus(OrderStatus.DELIVERED),
                totalComplaintsOpen,
                complaintRepository.countByStatusIn(List.of(ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED)),
                userRepository.countUsersByRole(Role.CUSTOMER)
        		);
    }

    @Override
    @Transactional
    public void deactivateUser(Long id) {

        LoginDetails user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id
                ));

        user.setActive(false);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void activateUser(Long id) {

        LoginDetails user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id
                ));

        user.setActive(true);
        userRepository.save(user);
    }

    @Override
    public List<AdminUserDTO> getAllActiveUsers() {

        return userRepository.findByIsActiveTrue()
                .stream()
                .map(user -> new AdminUserDTO(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getPhone(),
                        user.getRole(),
                        user.isActive()
                ))
                .toList();
    }

    @Override
    public List<AdminUserDTO> getAllIactiveUsers() {

        return userRepository.findByIsActiveFalse()
                .stream()
                .map(user -> new AdminUserDTO(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getPhone(),
                        user.getRole(),
                        user.isActive()
                ))
                .toList();
	}     
	
	
	
	 @Override
     @Transactional()
     public void registerAdmin(
    		 String fullName,
             String email,
             String phone,
             String password
             ){ 
		 
		 if(userRepository.findByEmail(email).isPresent()) {
			 throw new DuplicateResourceException(
				        "Email already registered: " + email
				    );
		 }
    	 
    	 LoginDetails user = new LoginDetails();
 		
 		user.setFullName(fullName);
 		user.setEmail(email);
 		if (password.length() < 8 || password.length() > 72) {
 			throw new BusinessException("Password must be 8 to 72 characters.");
 		}
 		user.setPassword(passwordEncoder.encode(password));
 		user.setPhone(phone);
 		user.setRole(Role.ADMIN);
 		user.setActive(true);   	 
    	 
    	 userRepository.save(user);
     }

	 @Override
	 public LoginDetailsShopkeer getShopKeeperDetail(Long id) {
		 LoginDetailsShopkeer shopkeeper =
				 shopKeeperRepository.findById(id)
			        .orElseThrow(() ->
			            new ResourceNotFoundException("Shopkeeper not found")
			        );
		return shopkeeper;
	 }
       

    // Get pending shopkeepers
    @Override
    public List<LoginDetailsShopkeer> getPendingShopkeepers() {

        return shopKeeperRepository.findByStatus(
                VerificationStatus.PENDING
        );
    }

    // Get all shopkeepers
    @Override
    public List<LoginDetailsShopkeer> getAllShopkeepers() {

        return shopKeeperRepository.findAll();
    }

    // Get one shopkeeper by ID
    @Override
    public LoginDetailsShopkeer getShopkeeperById(Long id) {

        return shopKeeperRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shopkeeper not found with id: " + id
                ));
    }

    // Approve shopkeeper
    @Override
    @Transactional
    public void approveShopkeeper(Long id) {

        LoginDetailsShopkeer shopkeeper = getShopkeeperById(id);

        if (shopkeeper.getStatus() != VerificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending applications can be approved."
            );
        }

        shopkeeper.setStatus(VerificationStatus.APPROVED);
        shopkeeper.setVerifiedAt(LocalDateTime.now());
        shopkeeper.setVerificationMessage(null);
        shopkeeper.getUser().setActive(true);

        shopKeeperRepository.save(shopkeeper);
    }

    // Reject shopkeeper
    @Override
    @Transactional
    public void rejectShopkeeper(
            Long id,
            String verificationMessage
    ) {

        LoginDetailsShopkeer shopkeeper = getShopkeeperById(id);

        if (shopkeeper.getStatus() != VerificationStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending applications can be rejected."
            );
        }

        shopkeeper.setStatus(VerificationStatus.REJECTED);
        shopkeeper.setVerifiedAt(LocalDateTime.now());
        shopkeeper.setVerificationMessage(verificationMessage);

        shopKeeperRepository.save(shopkeeper);
    }
}
