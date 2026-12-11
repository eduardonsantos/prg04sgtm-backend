package br.com.ifba.infrastructure.security;

import br.com.ifba.usuario.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Geração e leitura dos tokens JWT da API.
 */
@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.expiration-hours:8}")
    private long expirationHours;

    public String gerarToken(final Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiracao = agora.plus(Duration.ofHours(expirationHours));
        return Jwts.builder()
                .subject(usuario.getLogin())
                .claim("nome", usuario.getNome())
                .claim("nivelAcesso", usuario.getNivelAcesso())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiracao))
                .signWith(chave())
                .compact();
    }

    public String extrairLogin(final String token) {
        Claims claims = Jwts.parser()
                .verifyWith(chave())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return claims.getSubject();
    }

    public long getExpiracaoSegundos() {
        return Duration.ofHours(expirationHours).toSeconds();
    }

    private SecretKey chave() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
