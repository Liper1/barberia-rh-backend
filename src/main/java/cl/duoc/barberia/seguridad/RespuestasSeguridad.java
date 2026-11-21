package cl.duoc.barberia.seguridad;

import cl.duoc.barberia.excepcion.ErrorRespuesta;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Respuestas JSON de Spring Security, con el mismo formato que el resto de los errores:
 * - 401: no viene token o el token no sirve (no se sabe quien es).
 * - 403: se sabe quien es, pero su rol no tiene permiso.
 */
@Component
public class RespuestasSeguridad implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public RespuestasSeguridad(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        Object errorToken = request.getAttribute(JwtFiltro.ERROR_TOKEN);
        String mensaje = errorToken != null ? errorToken.toString() : "Debes iniciar sesión para acceder a este recurso.";
        escribir(response, request, HttpStatus.UNAUTHORIZED, mensaje);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        escribir(response, request, HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta acción.");
    }

    private void escribir(HttpServletResponse response, HttpServletRequest request, HttpStatus estado, String mensaje)
            throws IOException {
        ErrorRespuesta cuerpo = new ErrorRespuesta(LocalDateTime.now(), estado.value(), estado.getReasonPhrase(),
                mensaje, request.getRequestURI(), null);
        response.setStatus(estado.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), cuerpo);
    }
}
