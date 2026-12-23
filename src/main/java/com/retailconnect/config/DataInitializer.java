package com.retailconnect.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.retailconnect.entity.*;
import com.retailconnect.enums.Role;
import com.retailconnect.repository.*;
import lombok.RequiredArgsConstructor;

/** Creates the first admin and hashes any old plain text passwords. */
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        // old accounts stored plain text passwords: hash them once
//        users.findAll().stream().filter(u -> !u.getPassword().startsWith("$2"))
//                .forEach(u -> u.setPassword(encoder.encode(u.getPassword())));

    	
        if (!users.existsByRole(Role.ADMIN) && !adminEmail.isBlank() && adminPassword.length() >= 8) {
            LoginDetails admin = new LoginDetails();
            admin.setFullName("Administrator");
            admin.setEmail(adminEmail);
            admin.setPassword(encoder.encode(adminPassword));
            admin.setPhone("0000000000");
            admin.setRole(Role.ADMIN);
            users.save(admin);
        }
    }
}
