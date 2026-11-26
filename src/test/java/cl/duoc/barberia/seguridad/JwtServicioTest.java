package cl.duoc.barberia.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class JwtServicioTest {

    private final JwtServicio jwtServicio =
            new JwtServicio("clave-de-prueba-con-mas-de-treinta-y-dos-caracteres-1234567890", 15, 7);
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
    void noSeConfundenAccessYRefresh() {
        String access = jwtServicio.crearAccessToken(admin);
        String refresh = jwtServicio.crearRefreshToken(admin, 4);
        assertThrows(JwtException.class, () -> jwtServicio.leerRefreshToken(access));
        assertThrows(JwtException.class, () -> jwtServicio.leerAccessToken(refresh));
        assertEquals(new JwtServicio.DatosRefresh(1L, 4), jwtServicio.leerRefreshToken(refresh));
    }
}
