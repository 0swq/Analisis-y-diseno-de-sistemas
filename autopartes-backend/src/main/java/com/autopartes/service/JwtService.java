package com.autopartes.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.function.Function;

@Component
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiration-ms}")
    private long expirationMs;

    public String generateToken(String email) {
        return Jwts.builder()
                .subject(email)
                .claim("iatMs", System.currentTimeMillis())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSignKey())
                .compact();
    }

    private SecretKey getSignKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSignKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        if(userDetails instanceof UsuarioSecurityDetails u && u.credencialesActualizadas()!=null){
            var claims=extractAllClaims(token);
            var emitido=claims.getIssuedAt();
            Long milisegundos=claims.get("iatMs", Long.class);
            var limite=u.credencialesActualizadas().atZone(java.time.ZoneId.systemDefault()).toInstant();
            var instante=milisegundos!=null?java.time.Instant.ofEpochMilli(milisegundos):emitido==null?null:emitido.toInstant();
            if(instante==null || instante.isBefore(limite.truncatedTo(java.time.temporal.ChronoUnit.MILLIS)))return false;
        }
        return userDetails.isEnabled() && username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }
}
