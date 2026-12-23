package com.retailconnect.config;

import org.slf4j.LoggerFactory;

import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.retailconnect.repository.UserRepository;
import com.retailconnect.security.JwtAuthFilter;
import com.retailconnect.security.JwtService;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Login is handled by UserController + JWT; this stops Spring creating a default user. */
    @Bean
    UserDetailsService noDefaultUser() {
        return name -> { throw new UsernameNotFoundException(name); };
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, JwtService jwt, UserRepository users) throws Exception {
        http
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // CSRF disabled on request. The login cookie is SameSite=Lax, so other sites cannot POST with it.
            .csrf(c -> c.disable())
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/css/**", "/js/**", "/error", "/logout",
                        "/users/login", "/users/customer/register", "/users/shopkeeper/register").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/products/**").permitAll()
                .requestMatchers("/customer/**").hasRole("CUSTOMER")
                .requestMatchers("/shopkeeper/**").hasRole("SHOPKEEPER")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e.authenticationEntryPoint(
                    (req, res, ex) -> res.sendRedirect(req.getContextPath() + "/users/login"))
                    .accessDeniedHandler((req, res, ex) -> {
                        // shows in the console who was refused, where and why
                        LoggerFactory.getLogger(SecurityConfig.class).warn("403 {} {} user={} reason={}",
                                req.getMethod(), req.getRequestURI(),
                                SecurityContextHolder.getContext().getAuthentication(),
                                ex.getMessage());
                        res.sendError(403);
                    }))
            .formLogin(f -> f.disable())
            .httpBasic(b -> b.disable())
            .logout(l -> l.disable())                       // Position Reference
            .addFilterBefore(new JwtAuthFilter(jwt, users), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
