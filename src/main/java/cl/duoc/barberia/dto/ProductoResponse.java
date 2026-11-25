package cl.duoc.barberia.dto;

import cl.duoc.barberia.modelo.Producto;

/**
 * Producto tal como lo recibe el frontend.
 * "categoria" es el nombre de la categoria y "precioOferta" es null si no hay oferta.
 * "version" se devuelve en el PUT para detectar ediciones simultaneas.
 */
public record ProductoResponse(
        Long id,
        String codigo,
        String nombre,
        String categoria,
        String descripcion,
        Integer duracion,
        Integer precio,
        Integer precioOferta,
        Integer stock,
        Integer stockCritico,
        String imagen,
        Long version) {

    public static ProductoResponse desde(Producto p) {
        return new ProductoResponse(p.getId(), p.getCodigo(), p.getNombre(), p.getCategoria().getNombre(),
                p.getDescripcion(), p.getDuracion(), p.getPrecio(), p.getPrecioOferta(), p.getStock(),
                p.getStockCritico(), p.getImagen(), p.getVersion());
    }
}
