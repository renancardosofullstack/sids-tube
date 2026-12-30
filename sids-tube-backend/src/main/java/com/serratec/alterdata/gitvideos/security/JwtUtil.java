package com.serratec.alterdata.gitvideos.security;

import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);
    private static final int TAMANHO_MINIMO = 32;

    private final Key signingKey;

    // A chave vem da variável de ambiente JWT_SECRET e nunca deve ficar no código.
    public JwtUtil(@Value("${app.jwt.secret:}") String secret) {
        if (secret == null || secret.isBlank()) {
            log.warn("JWT_SECRET não definida: usando uma chave temporária. "
                    + "Todos os logins expiram quando o servidor reinicia.");
            this.signingKey = Keys.secretKeyFor(SignatureAlgorithm.HS256);
            return;
        }

        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < TAMANHO_MINIMO) {
            throw new IllegalStateException(
                    "JWT_SECRET precisa ter pelo menos " + TAMANHO_MINIMO + " caracteres");
        }
        this.signingKey = Keys.hmacShaKeyFor(bytes);
    }

    private Key getSigningKey() {
        return signingKey;
    }

    // Gera token usando apenas o e-mail
    public String generateToken(String username) {
        return generateToken(username, username);
    }

    // Gera token com claims personalizadas
    public String generateToken(String username, String nomeUsuario) {

        Map<String, Object> claims = new HashMap<>();
        claims.put("name", nomeUsuario);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(username) // email
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 1000 * 60 * 60)) // 1 hora
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    // Extrai todas as Claims do token
    public Claims extractClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    // Extrai e-mail do token
    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    // Extrai nome customizado
    public String extractName(String token) {
        Object name = extractClaims(token).get("name");
        return name != null ? name.toString() : null;
    }

    // Verifica expiração
    private boolean isTokenExpired(String token) {
        return extractClaims(token)
                .getExpiration()
                .before(new Date());
    }

    // Verifica validade final
    public boolean isTokenValid(String token, String username) {
        final String tokenUsername = extractUsername(token);
        return username.equals(tokenUsername) && !isTokenExpired(token);
    }

    // 🔥 NOVO MÉTODO – Extrai token do header HTTP
    public String getTokenFromRequest(HttpServletRequest request) {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7); // remove "Bearer "
        }

        return null;
    }
 // Verifica se o token é válido (sem precisar do username)
    public boolean isValidToken(String token) {
        try {
            return !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }

    // Extrai apenas o username (atalho)
    public String getUsernameFromToken(String token) {
        return extractUsername(token);
    }

}
