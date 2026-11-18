package cl.duoc.barberia.excepcion;

/** Se lanza cuando se busca algo que no existe. Se responde con 404. */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
