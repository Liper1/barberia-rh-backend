package cl.duoc.barberia.controlador;

import cl.duoc.barberia.dto.BoletaRequest;
import cl.duoc.barberia.dto.BoletaResponse;
import cl.duoc.barberia.dto.EstadoBoletaRequest;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import cl.duoc.barberia.servicio.BoletaServicio;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/boletas")
@Tag(name = "Boletas", description = "Compras (las \"órdenes\" del frontend). Un Cliente solo ve y crea las suyas; "
        + "el Vendedor solo lee; el Administrador puede todo.")
public class BoletaControlador {

    private final BoletaServicio boletaServicio;

    public BoletaControlador(BoletaServicio boletaServicio) {
        this.boletaServicio = boletaServicio;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR', 'CLIENTE')")
    @Operation(summary = "Lista boletas",
            description = "Administrador y Vendedor ven todas (o las de un usuario con ?usuarioId=). "
                    + "Un Cliente recibe solo las suyas y se ignora usuarioId.")
    public List<BoletaResponse> listar(@RequestParam(required = false) Long usuarioId,
                                       @Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        return boletaServicio.listar(sesion, usuarioId);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'VENDEDOR', 'CLIENTE')")
    @Operation(summary = "Obtiene una boleta", description = "Un Cliente recibe 403 si la boleta no es suya.")
    public BoletaResponse obtener(@PathVariable Long id, @Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        return boletaServicio.obtener(id, sesion);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'CLIENTE')")
    @Operation(summary = "Registra una compra (Cliente o Administrador)",
            description = "Valida stock, calcula precios y total en el servidor y descuenta el stock. Máximo 99 unidades por servicio. "
                    + "Si falta stock o la tarjeta es 4000000000000002, la boleta se guarda como Rechazada con su motivo "
                    + "y no se descuenta nada (igual que el checkout del frontend). Responde 201 en ambos casos.")
    public ResponseEntity<BoletaResponse> crear(@Valid @RequestBody BoletaRequest datos,
                                                @Parameter(hidden = true) @AuthenticationPrincipal UsuarioSesion sesion) {
        BoletaResponse creada = boletaServicio.crear(datos, sesion);
        return ResponseEntity.created(URI.create("/api/v1/boletas/" + creada.id())).body(creada);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Cambia el estado de una boleta (Administrador)",
            description = "Pasar a Rechazada devuelve el stock y deja el motivo 'Rechazada por el administrador.'; "
                    + "salir de Rechazada lo vuelve a descontar (409 si no alcanza) y limpia el motivo.")
    public BoletaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoBoletaRequest datos) {
        return boletaServicio.cambiarEstado(id, datos.estado());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Elimina una boleta y su detalle (Administrador)",
            description = "Si la boleta no estaba Rechazada, devuelve sus cupos al stock.")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        boletaServicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
