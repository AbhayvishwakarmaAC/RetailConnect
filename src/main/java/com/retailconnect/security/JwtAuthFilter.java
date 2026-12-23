package com.retailconnect.security;

import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import com.retailconnect.repository.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (JwtService.COOKIE.equals(c.getName()) && !c.getValue().isBlank()) authenticate(c.getValue());
            }
        }
        chain.doFilter(request, response);
    }

    private void authenticate(String token) {
        try {
            var claims = jwtService.parse(token);
            userRepository.findById(Long.valueOf(claims.getSubject()))
                    // deactivated or logged-out users are rejected immediately
                    .filter(u -> u.isActive() && claims.get("ver", Integer.class) == u.getTokenVersion())
                    .ifPresent(u -> SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(
                                    new AuthUser(u.getId(), u.getFullName(), u.getRole()), null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())))));
        } catch (JwtException | IllegalArgumentException e) {
            SecurityContextHolder.clearContext(); // bad or expired token = not logged in
        }
    }
}
