package cl.duoc.barberia.config;

import cl.duoc.barberia.modelo.Boleta;
import cl.duoc.barberia.modelo.Categoria;
import cl.duoc.barberia.modelo.DatosCliente;
import cl.duoc.barberia.modelo.DetalleBoleta;
import cl.duoc.barberia.modelo.Producto;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.BoletaRepositorio;
import cl.duoc.barberia.repositorio.CategoriaRepositorio;
import cl.duoc.barberia.repositorio.ProductoRepositorio;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Al iniciar, si la base esta vacia, carga los datos de prueba del frontend
 * (src/main/resources/datos_prueba.json): categorias, productos, usuarios y ordenes.
 * Las claves se guardan cifradas con BCrypt.
 */
@Component
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final CategoriaRepositorio categoriaRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final BoletaRepositorio boletaRepositorio;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    public CargaInicial(CategoriaRepositorio categoriaRepositorio, ProductoRepositorio productoRepositorio,
                        UsuarioRepositorio usuarioRepositorio, BoletaRepositorio boletaRepositorio,
                        PasswordEncoder passwordEncoder, ObjectMapper objectMapper) {
        this.categoriaRepositorio = categoriaRepositorio;
        this.productoRepositorio = productoRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
        this.boletaRepositorio = boletaRepositorio;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (categoriaRepositorio.count() > 0 || usuarioRepositorio.count() > 0) {
            log.info("Carga inicial omitida: la base ya tiene datos");
            return;
        }
        long inicio = System.currentTimeMillis();
        JsonNode raiz;
        try (InputStream entrada = new ClassPathResource("datos_prueba.json").getInputStream()) {
            raiz = objectMapper.readTree(entrada);
        }

        // Categorias: se guardan por nombre para enlazar los productos
        Map<String, Categoria> categorias = new HashMap<>();
        for (JsonNode nodo : raiz.get("categorias")) {
            Categoria categoria = new Categoria(nodo.get("nombre").asText(), texto(nodo, "descripcion"), texto(nodo, "imagen"));
            categorias.put(categoria.getNombre(), categoriaRepositorio.save(categoria));
        }

        // Productos: el id del JSON se traduce al id nuevo de la base
        Map<String, Producto> productos = new HashMap<>();
        for (JsonNode nodo : raiz.get("productos")) {
            Producto producto = new Producto();
            producto.setCodigo(nodo.get("codigo").asText());
            producto.setNombre(nodo.get("nombre").asText());
            producto.setCategoria(categorias.get(nodo.get("categoria").asText()));
            producto.setDescripcion(texto(nodo, "descripcion"));
            producto.setDuracion(nodo.get("duracion").asInt());
            producto.setPrecio(nodo.get("precio").asInt());
            producto.setPrecioOferta(nodo.get("precioOferta").isNull() ? null : nodo.get("precioOferta").asInt());
            producto.setStock(nodo.get("stock").asInt());
            producto.setStockCritico(nodo.get("stockCritico").asInt());
            producto.setImagen(texto(nodo, "imagen"));
            productos.put(nodo.get("id").asText(), productoRepositorio.save(producto));
        }

        Map<String, Usuario> usuarios = new HashMap<>();
        for (JsonNode nodo : raiz.get("usuarios")) {
            Usuario usuario = new Usuario();
            usuario.setRun(nodo.get("run").asText());
            usuario.setNombre(nodo.get("nombre").asText());
            usuario.setApellidos(nodo.get("apellidos").asText());
            usuario.setCorreo(nodo.get("correo").asText().toLowerCase());
            usuario.setClave(passwordEncoder.encode(nodo.get("clave").asText()));
            usuario.setTipo(nodo.get("tipo").asText());
            String fecha = texto(nodo, "fechaNacimiento");
            usuario.setFechaNacimiento(fecha == null || fecha.isBlank() ? null : LocalDate.parse(fecha));
            usuario.setRegion(nodo.get("region").asText());
            usuario.setComuna(nodo.get("comuna").asText());
            usuario.setDireccion(nodo.get("direccion").asText());
            usuarios.put(nodo.get("id").asText(), usuarioRepositorio.save(usuario));
        }

        // Ordenes del frontend = boletas. Se respetan el numero, la fecha, el estado y los precios guardados.
        int cantidadBoletas = 0;
        for (JsonNode nodo : raiz.get("ordenes")) {
            Boleta boleta = new Boleta();
            boleta.setFecha(LocalDate.parse(nodo.get("fecha").asText()));
            boleta.setUsuario(usuarios.get(nodo.get("usuarioId").asText()));
            boleta.setEstado(nodo.get("estado").asText());
            boleta.setMotivo(nodo.has("motivo") ? nodo.get("motivo").asText() : "");
            boleta.setTotal(nodo.get("total").asInt());

            JsonNode c = nodo.get("cliente");
            DatosCliente cliente = new DatosCliente();
            cliente.setNombre(c.get("nombre").asText());
            cliente.setApellidos(c.get("apellidos").asText());
            cliente.setCorreo(c.get("correo").asText());
            cliente.setRegion(c.get("region").asText());
            cliente.setComuna(c.get("comuna").asText());
            cliente.setCalle(c.get("calle").asText());
            cliente.setDepartamento(texto(c, "departamento"));
            cliente.setIndicaciones(texto(c, "indicaciones"));
            boleta.setCliente(cliente);

            for (JsonNode item : nodo.get("items")) {
                Producto producto = productos.get(item.get("productoId").asText());
                boleta.agregarDetalle(new DetalleBoleta(producto, item.get("nombre").asText(),
                        item.get("precio").asInt(), item.get("cantidad").asInt()));
            }
            // Mismo criterio que una compra nueva: numero = 10000 + id (en una base vacia, 10001 y 10002 como en el JSON)
            Boleta guardada = boletaRepositorio.save(boleta);
            guardada.setNumero(Boleta.numeroParaId(guardada.getId()));
            cantidadBoletas++;
        }

        log.info("Carga inicial fin: {} categorias, {} productos, {} usuarios, {} boletas en {} ms",
                categorias.size(), productos.size(), usuarios.size(), cantidadBoletas, System.currentTimeMillis() - inicio);
    }

    private String texto(JsonNode nodo, String campo) {
        JsonNode valor = nodo.get(campo);
        return valor == null || valor.isNull() ? null : valor.asText();
    }
}
