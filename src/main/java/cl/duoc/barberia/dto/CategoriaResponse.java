package cl.duoc.barberia.dto;

import cl.duoc.barberia.modelo.Categoria;

/** Categoria tal como la recibe el frontend. */
public record CategoriaResponse(Long id, String nombre, String descripcion, String imagen) {

    public static CategoriaResponse desde(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre(), categoria.getDescripcion(), categoria.getImagen());
    }
}
