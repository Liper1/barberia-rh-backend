package cl.duoc.barberia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Datos de un usuario para crearlo (Administrador) o editarlo (Administrador o el mismo usuario).
 * - clave: obligatoria al crear; al editar, si viene vacia se mantiene la actual.
 * - tipo: solo lo puede cambiar un Administrador; si no viene, se crea como Cliente.
 * El RUN se valida en el servicio (digito verificador).
 */
public record UsuarioRequest(
        @NotBlank(message = "El RUN es obligatorio.")
        String run,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 50, message = "El nombre puede tener hasta 50 caracteres.")
        String nombre,

        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 100, message = "Los apellidos pueden tener hasta 100 caracteres.")
        String apellidos,

        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 100, message = "El correo puede tener hasta 100 caracteres.")
        @Pattern(regexp = Patrones.CORREO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Patrones.MENSAJE_CORREO)
        String correo,

        // Vacia se permite (al editar significa "no cambiar la clave")
        @Pattern(regexp = "^$|^.{4,10}$", message = "La contraseña debe tener entre 4 y 10 caracteres.")
        String clave,

        @Pattern(regexp = "Administrador|Vendedor|Cliente", message = "El tipo debe ser Administrador, Vendedor o Cliente.")
        String tipo,

        @Past(message = "La fecha de nacimiento debe ser anterior a hoy.")
        LocalDate fechaNacimiento,

        @NotBlank(message = "La región es obligatoria.")
        @Size(max = 100, message = "La región puede tener hasta 100 caracteres.")
        String region,

        @NotBlank(message = "La comuna es obligatoria.")
        @Size(max = 100, message = "La comuna puede tener hasta 100 caracteres.")
        String comuna,

        @NotBlank(message = "La dirección es obligatoria.")
        @Size(max = 300, message = "La dirección puede tener hasta 300 caracteres.")
        String direccion) {

    /** Normaliza el correo antes de validarlo y guardarlo. */
    public UsuarioRequest {
        correo = Patrones.normalizarCorreo(correo);
    }
}
