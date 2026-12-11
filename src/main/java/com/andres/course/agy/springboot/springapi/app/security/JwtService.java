package com.andres.course.agy.springboot.springapi.app.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;

@Component
public class JwtService {

    // A secure base64-encoded or simple plain secret string (at least 256 bits / 32
    // bytes)
    @Value("${jwt.secret}")
    private String secretString;

    @Value("${jwt.cookie.secure:auto}")
    private String cookieSecure;

    @Value("${jwt.cookie.same-site:auto}")
    private String cookieSameSite;

    // Cookie name to store JWT
    private final String cookieName = "jwt_token";

    // Duration of token validity (1 day in milliseconds)
    private final long expirationMs = 86400000;

    private SecretKey getSigningKey() {
        byte[] keyBytes = secretString.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Generate a signed JWT token for the specified user email.
     *
     * @param email user email address
     * @return signed JWT token string
     */
    public String generateToken(String email) {
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * Extract email (subject) from a given JWT token.
     *
     * @param token JWT token string
     * @return email subject
     */
    public String extractEmail(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /**
     * Validate the token email matches and the token is not expired.
     *
     * @param token JWT token string
     * @param email expected email
     * @return true if valid, false otherwise
     */
    public boolean isTokenValid(String token, String email) {
        try {
            String tokenEmail = extractEmail(token);
            return tokenEmail.equals(email) && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isTokenExpired(String token) {
        try {
            Date expiration = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getExpiration();
            return expiration.before(new Date());
        } catch (Exception e) {
            return true;
        }
    }

    /**
     * Create an HttpOnly response cookie to hold the JWT token.
     *
     * @param jwtToken signed JWT token
     * @return ResponseCookie instance
     */
    public ResponseCookie createJwtCookie(String jwtToken) {
        return createJwtCookie(jwtToken, null);
    }

    /**
     * Create an HttpOnly response cookie to hold the JWT token, adapting
     * Secure/SameSite/Partitioned attributes for HTTPS cross-site requests.
     *
     * @param jwtToken signed JWT token
     * @param request  current HTTP servlet request (used when cookie attributes are set to auto)
     * @return ResponseCookie instance
     */
    public ResponseCookie createJwtCookie(String jwtToken, HttpServletRequest request) {
        return buildCookie(jwtToken, expirationMs / 1000, request);
    }

    /**
     * Create a blank, expired HttpOnly response cookie to clear JWT on logout.
     *
     * @return ResponseCookie instance
     */
    public ResponseCookie createCleanJwtCookie() {
        return createCleanJwtCookie(null);
    }

    /**
     * Create a blank, expired HttpOnly response cookie to clear JWT on logout.
     *
     * @param request current HTTP servlet request (used when cookie attributes are set to auto)
     * @return ResponseCookie instance
     */
    public ResponseCookie createCleanJwtCookie(HttpServletRequest request) {
        return buildCookie("", 0, request);
    }

    private ResponseCookie buildCookie(String value, long maxAgeSeconds, HttpServletRequest request) {
        boolean secure = resolveCookieSecure(request);
        String sameSite = resolveCookieSameSite(secure);
        boolean partitioned = secure && "None".equalsIgnoreCase(sameSite);

        return ResponseCookie.from(cookieName, value)
                .path("/")
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .partitioned(partitioned)
                .maxAge(maxAgeSeconds)
                .build();
    }

    private boolean resolveCookieSecure(HttpServletRequest request) {
        if (cookieSecure != null && !cookieSecure.isBlank() && !"auto".equalsIgnoreCase(cookieSecure.trim())) {
            return Boolean.parseBoolean(cookieSecure.trim());
        }
        if (cookieSameSite != null && "None".equalsIgnoreCase(cookieSameSite.trim())) {
            return true;
        }
        return isHttpsRequest(request);
    }

    private String resolveCookieSameSite(boolean secure) {
        if (cookieSameSite != null && !cookieSameSite.isBlank() && !"auto".equalsIgnoreCase(cookieSameSite.trim())) {
            return cookieSameSite.trim();
        }
        return secure ? "None" : "Lax";
    }

    private boolean isHttpsRequest(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        if (request.isSecure()) {
            return true;
        }
        String forwardedProto = request.getHeader("X-Forwarded-Proto");
        if (forwardedProto != null) {
            return Arrays.stream(forwardedProto.split(","))
                    .map(String::trim)
                    .anyMatch(proto -> "https".equalsIgnoreCase(proto));
        }
        return false;
    }

    /**
     * Extract JWT token from the HttpOnly cookie of a request.
     *
     * @param request servlet request
     * @return JWT token string, or null if not found
     */
    public String extractJwtFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        return Arrays.stream(request.getCookies())
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}
