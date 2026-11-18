package cl.duoc.barberia.excepcion;

/**
 * Se lanza cuando los datos no cumplen una regla del negocio
 * (RUN invalido, cantidad menor o igual a cero, etc.). Se responde con 400.
 * Si se indica el campo, el error aparece en "errores" igual que los de Bean Validation.
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
