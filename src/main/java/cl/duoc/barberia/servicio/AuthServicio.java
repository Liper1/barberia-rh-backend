package cl.duoc.barberia.servicio;

import cl.duoc.barberia.dto.LoginRequest;
import cl.duoc.barberia.dto.TokenResponse;
import cl.duoc.barberia.dto.UsuarioResponse;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import cl.duoc.barberia.seguridad.JwtServicio;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServicio {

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
        return new TokenResponse(jwtServicio.crearAccessToken(sesion), jwtServicio.crearRefreshToken(sesion), "Bearer",
                jwtServicio.segundosAccess(), UsuarioResponse.desde(usuario));
    }

    /**
     * Entrega un access token nuevo a partir de un refresh token valido.
     * Se vuelve a leer el usuario de la base, asi un usuario borrado no puede renovar
     * y un cambio de tipo se refleja en el token nuevo.
     */
    @Transactional(readOnly = true)
    public TokenResponse refrescar(String refreshToken) {
        Long id = jwtServicio.leerRefreshToken(refreshToken);
        Usuario usuario = usuarioRepositorio.findById(id)
                .orElseThrow(() -> new JwtException("El usuario del token ya no existe."));
        UsuarioSesion sesion = UsuarioSesion.desde(usuario);
        return new TokenResponse(jwtServicio.crearAccessToken(sesion), refreshToken, "Bearer",
                jwtServicio.segundosAccess(), UsuarioResponse.desde(usuario));
    }
}
