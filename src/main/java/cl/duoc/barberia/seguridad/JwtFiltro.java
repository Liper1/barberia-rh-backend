package cl.duoc.barberia.seguridad;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Lee el header "Authorization: Bearer <token>" de cada peticion.
 * Si el access token es valido, deja al usuario autenticado con su rol (ROLE_ADMIN, ROLE_VENDEDOR o ROLE_CLIENTE).
 * Si no hay token o es invalido, la peticion sigue como anonima y Spring Security
 * respondera 401 si la ruta lo exige.
 * (No es un @Component para que Spring Boot no lo registre dos veces.)
 */
public class JwtFiltro extends OncePerRequestFilter {

    /** Atributo que usa RespuestasSeguridad para explicar por que fue 401. */
    public static final String ERROR_TOKEN = "errorToken";

    private final JwtServicio jwtServicio;

    public JwtFiltro(JwtServicio jwtServicio) {
        this.jwtServicio = jwtServicio;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            try {
                UsuarioSesion usuario = jwtServicio.leerAccessToken(token);
                var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol()));
                var autenticacion = new UsernamePasswordAuthenticationToken(usuario, null, autoridades);
                SecurityContextHolder.getContext().setAuthentication(autenticacion);
            } catch (JwtException e) {
                request.setAttribute(ERROR_TOKEN, e.getMessage());
            }
        }
        filterChain.doFilter(request, response);
    }
}
