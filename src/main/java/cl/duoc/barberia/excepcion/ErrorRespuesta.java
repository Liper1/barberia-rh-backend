package cl.duoc.barberia.excepcion;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Formato unico de error de toda la API.
 * Ejemplo:
 * { "fecha": "...", "estado": 400, "error": "Bad Request",
 *   "mensaje": "Hay datos invalidos", "ruta": "/api/v1/usuarios",
 *   "errores": { "run": "El RUN no es valido" } }
 */
public record ErrorRespuesta(
        LocalDateTime fecha,
        int estado,
        String error,
        String mensaje,
        String ruta,
        Map<String, String> errores) {
}
