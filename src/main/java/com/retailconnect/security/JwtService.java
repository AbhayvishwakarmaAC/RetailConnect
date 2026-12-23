package com.retailconnect.security;

import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;
import com.retailconnect.entity.LoginDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
    public static final String COOKIE = "RC_TOKEN";

    private final SecretKey key;
    private final Duration expiry;
    private final boolean secureCookie;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiry-minutes}") long minutes,
                      @Value("${app.cookie.secure}") boolean secureCookie) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret.trim())); // rejects short keys
        this.expiry = Duration.ofMinutes(minutes);
        this.secureCookie = secureCookie;
    }

    public ResponseCookie loginCookie(LoginDetails user) {
        String token = Jwts.builder()
                .subject(user.getId().toString())
                .claim("ver", user.getTokenVersion())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiry.toMillis()))
                .signWith(key)
                .compact();
        return cookie(token, expiry);
    }

    public ResponseCookie logoutCookie() {
        return cookie("", Duration.ZERO);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value).httpOnly(true).secure(secureCookie)
                .sameSite("Lax").path("/").maxAge(maxAge).build();
    }

    /** Verifies signature and expiry; throws if either is wrong. */
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
