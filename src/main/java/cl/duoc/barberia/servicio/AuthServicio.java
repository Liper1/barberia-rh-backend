package cl.duoc.barberia.servicio;

import cl.duoc.barberia.dto.LoginRequest;
import cl.duoc.barberia.dto.TokenResponse;
import cl.duoc.barberia.dto.UsuarioResponse;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import cl.duoc.barberia.seguridad.JwtServicio;
import cl.duoc.barberia.seguridad.JwtServicio.DatosRefresh;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServicio {

    public static final String MENSAJE_SESION_INVALIDA = "La sesión ya no es válida. Inicia sesión de nuevo.";

    private static final Logger log = LoggerFactory.getLogger(AuthServicio.class);

    private final UsuarioRepositorio usuarioRepositorio;
    private final PasswordEncoder passwordEncoder;
    private final JwtServicio jwtServicio;

    public AuthServicio(UsuarioRepositorio usuarioRepositorio, PasswordEncoder passwordEncoder, JwtServicio jwtServicio) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.passwordEncoder = passwordEncoder;
        this.jwtServicio = jwtServicio;
    }

    /** Revisa correo y clave (BCrypt) y entrega access token + refresh token. */
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest datos) {
        String correo = datos.correo().trim().toLowerCase();
        Usuario usuario = usuarioRepositorio.findByCorreo(correo).orElse(null);
        if (usuario == null || !passwordEncoder.matches(datos.clave(), usuario.getClave())) {
            // Mismo mensaje en ambos casos para no revelar que correos existen
            throw new BadCredentialsException("Correo o contraseña incorrectos.");
        }
        UsuarioSesion sesion = UsuarioSesion.desde(usuario);
        return new TokenResponse(jwtServicio.crearAccessToken(sesion),
                jwtServicio.crearRefreshToken(sesion, usuario.getVersionToken()), "Bearer",
                jwtServicio.segundosAccess(), UsuarioResponse.desde(usuario));
    }

    /**
     * Entrega un access token nuevo y un refresh token NUEVO (rotacion).
     * El refresh usado queda invalido: se sube versionToken en la base solo si todavia
     * coincide con el del token (UPDATE condicional), asi dos usos del mismo refresh
     * al mismo tiempo no pueden ganar ambos.
     * Tambien se rechaza si hubo logout o cambio de clave despues de emitirlo.
     */
    @Transactional
    public TokenResponse refrescar(String refreshToken) {
        DatosRefresh datos = jwtServicio.leerRefreshToken(refreshToken);
        Usuario usuario = usuarioRepositorio.findById(datos.usuarioId())
                .orElseThrow(() -> new JwtException("El usuario del token ya no existe."));
        if (usuarioRepositorio.rotarVersionToken(usuario.getId(), datos.versionToken()) == 0) {
            throw new JwtException(MENSAJE_SESION_INVALIDA);
        }
        UsuarioSesion sesion = UsuarioSesion.desde(usuario);
        return new TokenResponse(jwtServicio.crearAccessToken(sesion),
                jwtServicio.crearRefreshToken(sesion, datos.versionToken() + 1), "Bearer",
                jwtServicio.segundosAccess(), UsuarioResponse.desde(usuario));
    }

    /**
     * Cierra la sesion: invalida todos los refresh token del usuario.
     * El access token sigue sirviendo hasta que venza (maximo 15 minutos), porque no se guarda en la base.
     */
    @Transactional
    public void cerrarSesion(UsuarioSesion sesion) {
        usuarioRepositorio.invalidarTokens(sesion.id());
        log.info("Logout: usuario {} cerro sesion y sus refresh token quedaron invalidos", sesion.id());
    }
}
