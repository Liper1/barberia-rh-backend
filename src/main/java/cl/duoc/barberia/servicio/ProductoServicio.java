package cl.duoc.barberia.servicio;

import cl.duoc.barberia.dto.ProductoRequest;
import cl.duoc.barberia.dto.ProductoResponse;
import cl.duoc.barberia.excepcion.ConflictoException;
import cl.duoc.barberia.excepcion.RecursoNoEncontradoException;
import cl.duoc.barberia.excepcion.ReglaNegocioException;
import cl.duoc.barberia.modelo.Categoria;
import cl.duoc.barberia.modelo.Producto;
import cl.duoc.barberia.repositorio.CategoriaRepositorio;
import cl.duoc.barberia.repositorio.DetalleBoletaRepositorio;
import cl.duoc.barberia.repositorio.ProductoRepositorio;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoServicio {

    private final ProductoRepositorio productoRepositorio;
    private final CategoriaRepositorio categoriaRepositorio;
    private final DetalleBoletaRepositorio detalleBoletaRepositorio;

    public ProductoServicio(ProductoRepositorio productoRepositorio, CategoriaRepositorio categoriaRepositorio,
                            DetalleBoletaRepositorio detalleBoletaRepositorio) {
        this.productoRepositorio = productoRepositorio;
        this.categoriaRepositorio = categoriaRepositorio;
        this.detalleBoletaRepositorio = detalleBoletaRepositorio;
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listar() {
        return productoRepositorio.findAll(Sort.by("id")).stream().map(ProductoResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtener(Long id) {
        return ProductoResponse.desde(buscar(id));
    }

    @Transactional
    public ProductoResponse crear(ProductoRequest datos) {
        String codigo = datos.codigo().trim().toUpperCase();
        if (productoRepositorio.existsByCodigoIgnoreCase(codigo)) {
            throw new ConflictoException("Ya existe un servicio con el código " + codigo + ".");
        }
        Producto producto = new Producto();
        producto.setCodigo(codigo);
        copiarDatos(datos, producto);
        return ProductoResponse.desde(productoRepositorio.save(producto));
    }

    /** Mensaje cuando dos personas editan el mismo servicio a la vez. */
    public static final String MENSAJE_EDITADO = "El servicio fue modificado por otra persona. Recarga y vuelve a intentar.";

    @Transactional
    public ProductoResponse actualizar(Long id, ProductoRequest datos) {
        Producto producto = buscar(id);
        if (datos.version() != null && !datos.version().equals(producto.getVersion())) {
            throw new ConflictoException(MENSAJE_EDITADO);
        }
        String codigo = datos.codigo().trim().toUpperCase();
        if (productoRepositorio.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw new ConflictoException("Ya existe un servicio con el código " + codigo + ".");
        }
        producto.setCodigo(codigo);
        copiarDatos(datos, producto);
        // flush para que la respuesta traiga la version nueva (y para detectar choques aqui mismo)
        productoRepositorio.flush();
        return ProductoResponse.desde(producto);
    }

    /** No se borra un producto que ya aparece en boletas (se perderia el historial). */
    @Transactional
    public void eliminar(Long id) {
        Producto producto = buscar(id);
        if (detalleBoletaRepositorio.existsByProductoId(id)) {
            throw new ConflictoException("No se puede eliminar " + producto.getNombre()
                    + " porque aparece en boletas. Puedes dejar su stock en 0.");
        }
        productoRepositorio.delete(producto);
    }

    private void copiarDatos(ProductoRequest datos, Producto producto) {
        if (datos.precioOferta() != null && datos.precioOferta() >= datos.precio()) {
            throw new ReglaNegocioException("precioOferta", "El precio de oferta debe ser menor que el precio.");
        }
        Categoria categoria = categoriaRepositorio.findByNombreIgnoreCase(datos.categoria().trim())
                .orElseThrow(() -> new ReglaNegocioException("categoria", "La categoría " + datos.categoria() + " no existe."));
        producto.setNombre(datos.nombre().trim());
        producto.setCategoria(categoria);
        producto.setDescripcion(datos.descripcion());
        producto.setDuracion(datos.duracion());
        producto.setPrecio(datos.precio());
        producto.setPrecioOferta(datos.precioOferta());
        producto.setStock(datos.stock());
        producto.setStockCritico(datos.stockCritico());
        producto.setImagen(datos.imagen());
    }

    private Producto buscar(Long id) {
        return productoRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el servicio con id " + id + "."));
    }
}
