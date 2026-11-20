package cl.duoc.barberia.dto;

import cl.duoc.barberia.modelo.DetalleBoleta;

/** Linea de la boleta tal como la recibe el frontend (precio unitario cobrado). */
public record ItemBoletaResponse(Long productoId, String nombre, Integer precio, Integer cantidad) {

    public static ItemBoletaResponse desde(DetalleBoleta d) {
        return new ItemBoletaResponse(d.getProducto().getId(), d.getNombre(), d.getPrecio(), d.getCantidad());
    }
}
