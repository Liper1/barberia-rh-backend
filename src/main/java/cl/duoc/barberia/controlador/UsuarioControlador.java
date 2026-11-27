package cl.duoc.barberia.controlador;

import cl.duoc.barberia.dto.UsuarioRequest;
import cl.duoc.barberia.dto.UsuarioResponse;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import cl.duoc.barberia.servicio.UsuarioServicio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Administración de usuarios (Administrador). Un Cliente puede ver y editar solo su propio perfil.")
public class UsuarioControlador {

    private final UsuarioServicio usuarioServicio;

    public UsuarioControlador(UsuarioServicio usuarioServicio) {
        this.usuarioServicio = usuarioServicio;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lista todos los usuarios (Administrador)")
    public List<UsuarioResponse> listar() {
        return usuarioServicio.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENTE')")
    @Operation(summary = "Obtiene un usuario (Administrador, o el Cliente dueño del perfil)")
    public UsuarioResponse obtener(@PathVariable Long id, @Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        return usuarioServicio.obtener(id, sesion);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crea un usuario de cualquier tipo (Administrador)",
            description = "La clave es obligatoria. Si no se envía tipo, se crea como Cliente.")
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody UsuarioRequest datos) {
        UsuarioResponse creado = usuarioServicio.crear(datos);
        return ResponseEntity.created(URI.create("/api/v1/usuarios/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENTE')")
    @Operation(summary = "Edita un usuario (Administrador, o el Cliente dueño del perfil)",
            description = "Si la clave viene vacía se mantiene la actual (si cambia, se invalidan los refresh token del usuario). "
                    + "Solo un Administrador puede cambiar el tipo; 409 si intenta cambiar el suyo o dejar el sistema sin Administradores.")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioRequest datos,
                                      @Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        return usuarioServicio.actualizar(id, datos, sesion);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Elimina un usuario sin boletas (Administrador)",
            description = "Responde 409 si el usuario tiene boletas, si intentas eliminar tu propia cuenta "
                    + "o si es el último Administrador.")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, @Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        usuarioServicio.eliminar(id, sesion);
        return ResponseEntity.noContent().build();
    }
}
