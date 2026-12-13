package com.airline.security;

import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
    private final SecretKey key;
    private final long ttlMillis;
    public JwtService(@Value("${security.jwt.secret-base64}") String secret,
            @Value("${security.jwt.ttl-ms:3600000}") long ttlMillis) {
        try { this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret)); }
        catch (Exception exception) { throw new IllegalStateException("Set JWT_SECRET_BASE64 to a base64-encoded secret of at least 32 bytes.", exception); }
        this.ttlMillis = ttlMillis;
    }
    public String issue(UserPrincipal user) {
        long now = System.currentTimeMillis();
        return Jwts.builder().subject(user.userId().toString()).claim("name", user.fullName()).claim("email", user.email())
                .claim("role", user.role()).issuedAt(new Date(now)).expiration(new Date(now + ttlMillis)).signWith(key).compact();
    }
    public UserPrincipal parse(String token) {
        Claims claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new UserPrincipal(Long.valueOf(claims.getSubject()), claims.get("name", String.class),
                claims.get("email", String.class), claims.get("role", String.class));
    }
    public long ttlMillis() { return ttlMillis; }
}
