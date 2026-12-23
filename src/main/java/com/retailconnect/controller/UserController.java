package com.retailconnect.controller;

import com.retailconnect.security.JwtService;
import java.io.IOException;
import java.time.LocalTime;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.retailconnect.entity.LoginDetails;
import com.retailconnect.entity.LoginDetailsShopkeer;
import com.retailconnect.enums.Role;
import com.retailconnect.enums.VerificationStatus;
import com.retailconnect.service.UserService;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Controller  // Mandatory
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
	
	private final UserService userService;
	private final JwtService jwtService;
	
	@GetMapping("/login")
	public String renderLoginPage() {
//		System.out.println("In render List "+map);     
//		map.addAttribute("server_time", LocalTime.now());
		return "auth/login"; 		
	}
	
	@PostMapping("/login")
	public String renderLogin(
	        @RequestParam("email") String email,
	        @RequestParam("password") String pass,
	        HttpServletResponse response,
	        Model model) {

	    try {

	        // Authenticate user through service
	        LoginDetails user = userService.login(email, pass);

	        // Check role
	        switch (user.getRole()) {

	            case ADMIN:
	                response.addHeader("Set-Cookie", jwtService.loginCookie(user).toString());
	                return "redirect:/admin/dashboard";

	            case SHOPKEEPER:

	                LoginDetailsShopkeer shop = user.getShopKeeper();

	                if (shop == null) {
	                    model.addAttribute("error",
	                            "Shopkeeper details not found");
	                    return "auth/login";
	                }

	                if (shop.getStatus() == VerificationStatus.APPROVED) {

	                    response.addHeader("Set-Cookie", jwtService.loginCookie(user).toString());
	                    return "redirect:/shopkeeper/home";
	                }

	                if (shop.getStatus() == VerificationStatus.PENDING) {
	                    model.addAttribute("error",
	                            "Your account is waiting for admin approval");
	                } else {
	                    model.addAttribute("error",
	                            "Your shopkeeper registration was rejected");
	                }

	                return "auth/login";

	            case CUSTOMER:
	                response.addHeader("Set-Cookie", jwtService.loginCookie(user).toString());
	                return "redirect:/customer/home";

	            default:
	                model.addAttribute("error", "Invalid user role");
	                return "auth/login";
	        }

	    } catch (RuntimeException ex) {

	        model.addAttribute("error", ex.getMessage());
	        return "auth/login";
	    }
	}	
	
	
	@GetMapping("/customer/register")
	public String renderRegisterPage() {
		System.out.println("In render List ");    
//		map.addAttribute("server_time", LocalTime.now());
		return "auth/register"; 
	}
	
	@PostMapping("/customer/register")
	public String renderRegister(
			    @RequestParam String fullName,
		        @RequestParam String email,
		        @RequestParam String phone,
		        @RequestParam String password,
		        @RequestParam Role role,
		        RedirectAttributes redirectAttributes
	        ){			
		userService.registerCustomer(
                fullName, email, phone, password, role
        );
		
		
		redirectAttributes.addFlashAttribute(
		        "success", "Registration successful! Please login."
		    );
		
		return "redirect:/users/login";
	}
	
	
	
	
	
		
	@GetMapping("/shopkeeper/register")
	public String renderRegisterAsShopPage(Model map) {
		System.out.println("In render List resioter "+map);
     
		map.addAttribute("server_time", LocalTime.now());
		return "auth/shopkeeper-register";	
	}
	
	
		
	@PostMapping("/shopkeeper/register")
	public String renderRegisterAsShop(
			    @RequestParam String fullName,
		        @RequestParam String email,
		        @RequestParam String phone,
		        @RequestParam String password, 
		        @RequestParam String shopName,
		        @RequestParam String shopAddress,
		        @RequestParam("shopImage") MultipartFile shopImage,
		        @RequestParam Double latitude,
		        @RequestParam Double longitude,
		        @RequestParam Role role,
		        RedirectAttributes redirectAttributes
	        ) throws IOException {
		
		userService.registerShopkeeper(
                fullName, email, phone, password, role, shopName,shopAddress, shopImage, latitude, longitude
        ) ;
		
		redirectAttributes.addFlashAttribute(
		        "success", "Registration successful! Admin Will Verify."
		    );
		
		return "redirect:/users/login";
	}
	
}
