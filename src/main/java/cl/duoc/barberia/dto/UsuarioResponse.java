package cl.duoc.barberia.dto;

import cl.duoc.barberia.modelo.Usuario;
import java.time.LocalDate;

/** Usuario tal como lo recibe el frontend. Nunca incluye la clave. */
public record UsuarioResponse(
        Long id,
        String run,
        String nombre,
        String apellidos,
        String correo,
        String tipo,
        LocalDate fechaNacimiento,
        String region,
        String comuna,
        String direccion) {

    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getApellidos(), u.getCorreo(), u.getTipo(),
                u.getFechaNacimiento(), u.getRegion(), u.getComuna(), u.getDireccion());
    }
}
