package cl.duoc.barberia.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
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
 * Crea y valida los tokens JWT (firmados con HS256).
 * - access token: dura pocos minutos y se manda en cada peticion (Authorization: Bearer ...).
 * - refresh token: dura dias y solo sirve para pedir un access token nuevo.
 * El claim "uso" dice de que tipo es, para que no se pueda usar uno en lugar del otro.
 * El refresh token ademas lleva "ver" (versionToken del usuario): si en la base cambio
 * (logout, cambio de clave o rotacion), el refresh deja de servir.
 */
@Service
public class JwtServicio {

    public static final String USO_ACCESS = "access";
    public static final String USO_REFRESH = "refresh";

    /** Datos que trae un refresh token valido. */
    public record DatosRefresh(Long usuarioId, int versionToken) {
    }

    private final SecretKey clave;
    private final Duration duracionAccess;
    private final Duration duracionRefresh;

    public JwtServicio(@Value("${jwt.secreto}") String secreto,
                       @Value("${jwt.minutos-access}") long minutosAccess,
                       @Value("${jwt.dias-refresh}") long diasRefresh) {
        // Lanza WeakKeyException si la clave tiene menos de 256 bits (32 bytes)
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.duracionAccess = Duration.ofMinutes(minutosAccess);
        this.duracionRefresh = Duration.ofDays(diasRefresh);
    }

    public String crearAccessToken(UsuarioSesion usuario) {
        return Jwts.builder()
                .subject(String.valueOf(usuario.id()))
                .claim("correo", usuario.correo())
                .claim("tipo", usuario.tipo())
                .claim("uso", USO_ACCESS)
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plus(duracionAccess)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    public String crearRefreshToken(UsuarioSesion usuario, int versionToken) {
        return Jwts.builder()
                .subject(String.valueOf(usuario.id()))
                .claim("uso", USO_REFRESH)
                .claim("ver", versionToken)
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plus(duracionRefresh)))
                .signWith(clave, Jwts.SIG.HS256)
                .compact();
    }

    /** Valida firma y vencimiento de un access token y devuelve el usuario que trae. */
    public UsuarioSesion leerAccessToken(String token) {
        Claims claims = leer(token, USO_ACCESS);
        return new UsuarioSesion(Long.valueOf(claims.getSubject()), claims.get("correo", String.class),
                claims.get("tipo", String.class));
    }

    /** Valida un refresh token y devuelve el id del usuario y la version con que se emitio. */
    public DatosRefresh leerRefreshToken(String token) {
        Claims claims = leer(token, USO_REFRESH);
        Integer version = claims.get("ver", Integer.class);
        if (version == null) {
            throw new JwtException("Token inválido o expirado.");
        }
        return new DatosRefresh(Long.valueOf(claims.getSubject()), version);
    }

    public long segundosAccess() {
        return duracionAccess.toSeconds();
    }

    private Claims leer(String token, String usoEsperado) {
        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new JwtException("Token inválido o expirado.");
        }
        if (!usoEsperado.equals(claims.get("uso", String.class))) {
            throw new JwtException("El token no es de tipo " + usoEsperado + ".");
        }
        return claims;
    }
}
