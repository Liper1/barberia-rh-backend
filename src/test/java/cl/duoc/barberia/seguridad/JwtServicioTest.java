package cl.duoc.barberia.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtServicioTest {

    private static final String SECRETO = "clave-de-prueba-con-mas-de-treinta-y-dos-caracteres-1234567890";

    private final JwtServicio jwtServicio = new JwtServicio(SECRETO, 15, 7);
    private final UsuarioSesion admin = new UsuarioSesion(1L, "admin@duoc.cl", "Administrador");

    @Test
    void firmaConHs256() {
        String token = jwtServicio.crearAccessToken(admin);
        String cabecera = new String(Base64.getUrlDecoder().decode(token.split("\\.")[0]), StandardCharsets.UTF_8);
        assertEquals("{\"alg\":\"HS256\"}", cabecera);
    }

    @Test
    void elAccessTokenTraeElUsuario() {
        UsuarioSesion leido = jwtServicio.leerAccessToken(jwtServicio.crearAccessToken(admin));
        assertEquals(admin, leido);
        assertEquals("ADMIN", leido.rol());
    }

    @Test
    void tokenVencidoEsRechazado() {
        // Mismo formato y misma clave, pero vencido hace un minuto
        String vencido = Jwts.builder()
                .subject("1")
                .claim("correo", "admin@duoc.cl")
                .claim("tipo", "Administrador")
                .claim("uso", JwtServicio.USO_ACCESS)
                .issuedAt(Date.from(Instant.now().minusSeconds(1000)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        JwtException error = assertThrows(JwtException.class, () -> jwtServicio.leerAccessToken(vencido));
        assertEquals("Token inválido o expirado.", error.getMessage());
    }

    @Test
    void tokenFirmadoConOtraClaveEsRechazado() {
        JwtServicio otroServidor = new JwtServicio("otra-clave-distinta-que-tambien-tiene-32-caracteres-o-mas", 15, 7);
        String ajeno = otroServidor.crearAccessToken(admin);
        String refreshAjeno = otroServidor.crearRefreshToken(admin, 0);

        assertThrows(JwtException.class, () -> jwtServicio.leerAccessToken(ajeno));
        assertThrows(JwtException.class, () -> jwtServicio.leerRefreshToken(refreshAjeno));
    }

    @Test
    void sinSecretoUsaElDeDesarrollo() {
        JwtServicio sinConfigurar = new JwtServicio("", 15, 7);
        JwtServicio conElDeDesarrollo = new JwtServicio(JwtServicio.SECRETO_DESARROLLO, 15, 7);
        assertEquals(admin, conElDeDesarrollo.leerAccessToken(sinConfigurar.crearAccessToken(admin)));
    }

    @Test
    void noSeConfundenAccessYRefresh() {
        String access = jwtServicio.crearAccessToken(admin);
        String refresh = jwtServicio.crearRefreshToken(admin, 4);
        assertThrows(JwtException.class, () -> jwtServicio.leerRefreshToken(access));
        assertThrows(JwtException.class, () -> jwtServicio.leerAccessToken(refresh));
        assertEquals(new JwtServicio.DatosRefresh(1L, 4), jwtServicio.leerRefreshToken(refresh));
    }
}
