package cl.duoc.barberia.dto;

/**
 * Respuesta de login y refresh.
 * - accessToken: va en "Authorization: Bearer ..." (dura 15 minutos).
 * - refreshToken: sirve UNA vez para pedir tokens nuevos en /api/v1/auth/refresh (dura 7 dias).
 * - expiraEn: segundos que dura el accessToken.
 * - usuario: datos del usuario, sin la clave.
 */
public record TokenResponse(
        String accessToken,
        String refreshToken,
        String tipoToken,
        long expiraEn,
        UsuarioResponse usuario) {
}
