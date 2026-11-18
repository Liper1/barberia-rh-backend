package cl.duoc.barberia.excepcion;

/**
 * Se lanza cuando la operacion choca con datos que ya existen
 * (correo repetido, categoria con productos, etc.). Se responde con 409.
 */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
