package cl.duoc.barberia.dto;

/** Expresiones regulares compartidas por varios DTO. */
public final class Patrones {

    /** Igual que validarCorreo() del frontend: solo @duoc.cl, @profesor.duoc.cl o @gmail.com. */
    public static final String CORREO = "^[^\\s@]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$";

    public static final String MENSAJE_CORREO = "Solo se aceptan correos @duoc.cl, @profesor.duoc.cl o @gmail.com.";

    private Patrones() {
    }

    /**
     * Quita espacios y pasa a minusculas: " Admin@Duoc.CL " -> "admin@duoc.cl".
     * Se llama desde el constructor de los records, ANTES de que Bean Validation revise el @Pattern.
     */
    public static String normalizarCorreo(String correo) {
        return correo == null ? null : correo.trim().toLowerCase();
    }
}
