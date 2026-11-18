package cl.duoc.barberia.servicio;

import cl.duoc.barberia.dto.CategoriaRequest;
import cl.duoc.barberia.dto.CategoriaResponse;
import cl.duoc.barberia.excepcion.ConflictoException;
import cl.duoc.barberia.excepcion.RecursoNoEncontradoException;
import cl.duoc.barberia.modelo.Categoria;
import cl.duoc.barberia.repositorio.CategoriaRepositorio;
import cl.duoc.barberia.repositorio.ProductoRepositorio;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaServicio {

    private final CategoriaRepositorio categoriaRepositorio;
    private final ProductoRepositorio productoRepositorio;

    public CategoriaServicio(CategoriaRepositorio categoriaRepositorio, ProductoRepositorio productoRepositorio) {
        this.categoriaRepositorio = categoriaRepositorio;
        this.productoRepositorio = productoRepositorio;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepositorio.findAll(Sort.by("id")).stream().map(CategoriaResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse obtener(Long id) {
        return CategoriaResponse.desde(buscar(id));
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest datos) {
        String nombre = datos.nombre().trim();
        if (categoriaRepositorio.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe una categoría llamada " + nombre + ".");
        }
        Categoria categoria = new Categoria(nombre, datos.descripcion(), datos.imagen());
        return CategoriaResponse.desde(categoriaRepositorio.save(categoria));
    }

    @Transactional
    public CategoriaResponse actualizar(Long id, CategoriaRequest datos) {
        Categoria categoria = buscar(id);
        String nombre = datos.nombre().trim();
        if (categoriaRepositorio.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoException("Ya existe una categoría llamada " + nombre + ".");
        }
        categoria.setNombre(nombre);
        categoria.setDescripcion(datos.descripcion());
        categoria.setImagen(datos.imagen());
        return CategoriaResponse.desde(categoria);
    }

    /** No se puede borrar una categoria que todavia tiene productos. */
    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);
        if (productoRepositorio.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar la categoría " + categoria.getNombre()
                    + " porque tiene servicios asociados.");
        }
        categoriaRepositorio.delete(categoria);
    }

    private Categoria buscar(Long id) {
        return categoriaRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría con id " + id + "."));
    }
}
