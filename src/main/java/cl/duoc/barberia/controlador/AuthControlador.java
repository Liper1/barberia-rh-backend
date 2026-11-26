package cl.duoc.barberia.controlador;

import cl.duoc.barberia.dto.LoginRequest;
import cl.duoc.barberia.dto.RefreshRequest;
import cl.duoc.barberia.dto.RegistroRequest;
import cl.duoc.barberia.dto.TokenResponse;
import cl.duoc.barberia.dto.UsuarioResponse;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import cl.duoc.barberia.servicio.AuthServicio;
import cl.duoc.barberia.servicio.UsuarioServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión con JWT, renovación del token y registro de clientes.")
public class AuthControlador {

    private final AuthServicio authServicio;
    private final UsuarioServicio usuarioServicio;

    public AuthControlador(AuthServicio authServicio, UsuarioServicio usuarioServicio) {
        this.authServicio = authServicio;
        this.usuarioServicio = usuarioServicio;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Inicia sesión (público)",
            description = "Devuelve un accessToken (15 min), un refreshToken (7 días) y los datos del usuario. 401 si el correo o la clave no coinciden.")
    public TokenResponse login(@Valid @RequestBody LoginRequest datos) {
        return authServicio.login(datos);
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(summary = "Renueva el accessToken (público)",
            description = "Recibe el refreshToken y entrega un accessToken nuevo y un refreshToken NUEVO (rotación): "
                    + "el refreshToken usado deja de servir. 401 si venció, no es de tipo refresh, ya fue usado, "
                    + "o hubo logout o cambio de clave.")
    public TokenResponse refrescar(@Valid @RequestBody RefreshRequest datos) {
        return authServicio.refrescar(datos.refreshToken());
    }

    @PostMapping("/registro")
    @SecurityRequirements
    @Operation(summary = "Registra un Cliente nuevo (público)",
            description = "Valida RUN, correo (@duoc.cl, @profesor.duoc.cl o @gmail.com) y que no estén repetidos (409).")
    public ResponseEntity<UsuarioResponse> registrar(@Valid @RequestBody RegistroRequest datos) {
        UsuarioResponse creado = usuarioServicio.registrar(datos);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + creado.id())).body(creado);
    }

    @PostMapping("/logout")
    @Operation(summary = "Cierra la sesión (cualquier usuario con token)",
            description = "Invalida todos los refresh token del usuario del accessToken. Responde 204. "
                    + "El accessToken sigue sirviendo hasta que venza (15 min): el frontend debe borrarlo.")
    public ResponseEntity<Void> logout(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        authServicio.cerrarSesion(sesion);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/yo")
    @Operation(summary = "Devuelve el usuario dueño del token (cualquier rol)")
    public UsuarioResponse yo(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        return UsuarioResponse.desde(usuarioServicio.buscar(sesion.id()));
    }
}
