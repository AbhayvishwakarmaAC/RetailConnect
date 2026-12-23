package com.retailconnect.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.retailconnect.dto.AdminDashboardDTO;
import com.retailconnect.dto.AdminUserDTO;
import com.retailconnect.entity.LoginDetails;
import com.retailconnect.entity.LoginDetailsShopkeer;
import com.retailconnect.service.AdminService;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {

        AdminDashboardDTO dashboard =
                adminService.getDashboardData();

        model.addAttribute("stats", dashboard);
        model.addAttribute("totalUsers", dashboard.getTotalUsers());
        model.addAttribute("activeUsers", dashboard.getActiveUsers());
        model.addAttribute("inactiveUsers", dashboard.getInactiveUsers());
        model.addAttribute("pendingShopkeepers",dashboard.getPendingShopkeepers());
        model.addAttribute("totalCustomerUsers", dashboard.getInactiveUsers()                      
        );
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String getUsers(Model model) {

        List<AdminUserDTO> users = adminService.getAllUsers();

        model.addAttribute("users", users);

        return "admin/users";
    }

    @PostMapping("/users/deactivate/{id}")
    public String deactivate(@PathVariable Long id) {

        adminService.deactivateUser(id);

        return "redirect:/admin/users";
    }

    @PostMapping("/users/activate/{id}")
    public String activate(@PathVariable Long id) {

        adminService.activateUser(id);

        return "redirect:/admin/users";
    }

    @GetMapping("/users/active")
    public String getActiveUsers(Model model) {

        List<AdminUserDTO> users =
                adminService.getAllActiveUsers();

        model.addAttribute("users", users);

        return "admin/active-users";
    }

    @GetMapping("/users/inactive")
    public String getInactiveUsers(Model model) {

        List<AdminUserDTO> users =
                adminService.getAllIactiveUsers();

        model.addAttribute("users", users);

        return "admin/inactive-users";
    }

    @GetMapping("/create")
    public String createAdminForm(Model model) {

        model.addAttribute("adminDTO", new LoginDetails());

        return "admin/create-admin";
    }

    @PostMapping("/create")
    public String createAdmin(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String password,
            RedirectAttributes redirectAttributes
    ) {

        adminService.registerAdmin(
                fullName,
                email,
                phone,
                password
        );

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Registration successful! Please login."
        );

        return "redirect:/admin/dashboard";
    }
    
    
    @GetMapping("/shopkeepers/{id}")
    public String viewShopKeeeper(@PathVariable Long id,Model model) {
        
    	LoginDetailsShopkeer user = adminService.getShopKeeperDetail(id);  	
        model.addAttribute("shopkeeper", user);

        return "admin/shopkeeper-details";
    }

    // View pending shopkeepers
    @GetMapping("/shopkeepers/pending")
    public String getPendingShopkeepers(Model model) {

        List<LoginDetailsShopkeer> shopkeepers =
                adminService.getPendingShopkeepers();

        model.addAttribute("pendingShopkeepers", shopkeepers);

        return "admin/pending-shopkeepers";
    }

    // View all shopkeepers
    @GetMapping("/shopkeepers")
    public String getAllShopkeepers(Model model) {

        List<LoginDetailsShopkeer> shopkeepers =
                adminService.getAllShopkeepers();

        model.addAttribute("shopkeepers", shopkeepers);

        return "admin/all-shopkeepers";
    }

    // Approve shopkeeper
    @PostMapping("/shopkeepers/approve/{id}")
    public String approveShopkeeper(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes
    ) {

        adminService.approveShopkeeper(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Shopkeeper approved successfully."
        );

        return "redirect:/admin/shopkeepers/" + id;
    }

    // Reject shopkeeper
    @PostMapping("/shopkeepers/reject/{id}")
    public String rejectShopkeeper(
            @PathVariable Long id,
            @RequestParam String verificationMessage,
            RedirectAttributes redirectAttributes
    ) {

        adminService.rejectShopkeeper(id, verificationMessage);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Shopkeeper rejected successfully."
        );

        return "redirect:/admin/shopkeepers/" + id;
    }
}