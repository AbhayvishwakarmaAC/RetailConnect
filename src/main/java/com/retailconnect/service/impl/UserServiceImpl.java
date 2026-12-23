package com.retailconnect.service.impl;

import java.io.IOException;
import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.retailconnect.entity.LoginDetails;
import com.retailconnect.entity.LoginDetailsShopkeer;
import com.retailconnect.enums.Role;
import com.retailconnect.enums.VerificationStatus;
import com.retailconnect.exception.BusinessException;
import com.retailconnect.exception.DuplicateResourceException;
import com.retailconnect.repository.ShopKeeperRepository;
import com.retailconnect.repository.UserRepository;
import com.retailconnect.service.UserService;
import com.retailconnect.util.GeoUtil;

import lombok.RequiredArgsConstructor;

@Service  //declares a spring bean - B.L @Component)
@Transactional(readOnly = true) // Beigin the Transaction Automatic As we did not given In UserDaoImpl
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
     public final UserRepository userRepository;
     public  final ShopKeeperRepository shopKeeperRepository;
     private final PasswordEncoder passwordEncoder;
     private final ImageService imageService;
	
//     public UserServiceImpl(UserRepository userDao,ShopKeeperRepository shopKeeperDao ) {
//         this.userRepository = userDao;
//         this.shopKeeperRepository = shopKeeperDao;
//     }
		
     @Override
 	public Optional<LoginDetails> getUsersByEmail(String email) {
 		
 		return userRepository.findByEmail(email);
     }    
     
     
     @Override
     public LoginDetails login(String email, String password) {

         LoginDetails user = userRepository.findByEmail(email)
                 .orElseThrow(() ->
                     new RuntimeException("Invalid email or password")
                 );

         if (!passwordEncoder.matches(password, user.getPassword())) {
             throw new RuntimeException("Invalid email or password");
         }

         if (!user.isActive()) {
             throw new RuntimeException("Your account is inactive or awaiting admin approval");
         }


         return user;
     }
     
     
     @Override
     @Transactional()
     public void registerCustomer(
    		 String fullName,
             String email,
             String phone,
             String password,
             Role role
             ){ 
    	 
    	 if(userRepository.findByEmail(email).isPresent()) {
			 throw new DuplicateResourceException(
				        "Email already registered: " + email
				    );
		 }
    	 
    	 LoginDetails user = new LoginDetails();
 		
 		user.setFullName(fullName);
 		user.setEmail(email);
 		user.setPassword(encode(password));
 		user.setPhone(phone);
 		user.setRole(Role.CUSTOMER);
 		user.setActive(true);
    	 
    	 
    	 userRepository.save(user);
     }
     
     
//     @Override
//     @Transactional()
//     public void saveShopKeeperUser(LoginDetails user, LoginDetailsShopkeer shop) {  	 
//    	 LoginDetails savedUser = userRepository.save(user);
//
//    	 shop.setUser(savedUser);
//    	 shopKeeperRepository.save(shop);
//  	 
//     }

	 @Override
	 @Transactional()
	 public void registerShopkeeper (
			 String fullName, 
			 String email, 
			 String phone, 
			 String password, 
			 Role role,
			 String shopName,
			 String shopAddress,
		   	MultipartFile shopImage,
		   	Double latitude,
		   	Double longitude) throws IOException {

		 if (!GeoUtil.valid(latitude, longitude)) {
			 throw new BusinessException("Enter valid coordinates.");
		 }
		
		 if(userRepository.findByEmail(email).isPresent()) {
			 throw new DuplicateResourceException(
				        "Email already registered: " + email
				    );
		 }
		 
		 LoginDetails user = new LoginDetails();

	        user.setFullName(fullName);
	        user.setEmail(email);
	        user.setPhone(phone);
	        user.setPassword(encode(password));
	        user.setRole(Role.SHOPKEEPER);
	        user.setActive(false);
	       
	        LoginDetails savedUser = 	 userRepository.save(user);
		 
	        LoginDetailsShopkeer shop = new LoginDetailsShopkeer();
	        shop.setShopName(shopName);
	        shop.setShopAddress(shopAddress);
	        shop.setUser(savedUser);
	        shop.setStatus(VerificationStatus.PENDING);
	        shop.setLatitude(latitude);
	        shop.setLongitude(longitude);
	        shop.setImage(imageService.saveCompressed(shopImage));
	        shopKeeperRepository.save(shop);
	 }

	 private String encode(String password) {

		    String regex = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%!&*]).{8,72}$";

		    if (password == null || !password.matches(regex)) {

		        throw new BusinessException(
		            "Password must contain 8-72 characters, at least one uppercase, one lowercase, one digit and one special character."
		        );
		    }

		    return passwordEncoder.encode(password);
		}
}
