package cl.duoc.barberia.seguridad;

import cl.duoc.barberia.modelo.Usuario;

/**
 * Usuario que hizo la peticion, sacado del token JWT.
 * Los servicios lo reciben para saber quien es (por ejemplo, un cliente
 * solo puede ver sus propias boletas).
 */
public record UsuarioSesion(Long id, String correo, String tipo) {

    public static UsuarioSesion desde(Usuario usuario) {
        return new UsuarioSesion(usuario.getId(), usuario.getCorreo(), usuario.getTipo());
    }

    /** Rol de Spring Security segun el tipo: ADMIN, VENDEDOR o CLIENTE. */
    public String rol() {
        return rolDeTipo(tipo);
    }

    public boolean esAdmin() {
        return Usuario.ADMINISTRADOR.equals(tipo);
    }

    public boolean esCliente() {
        return Usuario.CLIENTE.equals(tipo);
    }

    public static String rolDeTipo(String tipo) {
        if (Usuario.ADMINISTRADOR.equals(tipo)) {
            return "ADMIN";
        }
        if (Usuario.VENDEDOR.equals(tipo)) {
            return "VENDEDOR";
        }
        return "CLIENTE";
    }
}
