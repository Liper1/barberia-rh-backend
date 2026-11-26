package cl.duoc.barberia.servicio;

import cl.duoc.barberia.dto.BoletaRequest;
import cl.duoc.barberia.dto.BoletaResponse;
import cl.duoc.barberia.dto.ItemBoletaRequest;
import cl.duoc.barberia.excepcion.ConflictoException;
import cl.duoc.barberia.excepcion.RecursoNoEncontradoException;
import cl.duoc.barberia.excepcion.ReglaNegocioException;
import cl.duoc.barberia.modelo.Boleta;
import cl.duoc.barberia.modelo.DetalleBoleta;
import cl.duoc.barberia.modelo.Producto;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.BoletaRepositorio;
import cl.duoc.barberia.repositorio.ProductoRepositorio;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logica de las compras (boletas). Todo lo que toca stock ocurre dentro de una
 * transaccion: si algo falla a mitad de camino, no se descuenta nada.
 */
@Service
public class BoletaServicio {

    /** Igual que en el frontend (lib/validaciones.js): esta tarjeta siempre es rechazada. */
    public static final String TARJETA_RECHAZADA = "4000000000000002";

    private static final Logger log = LoggerFactory.getLogger(BoletaServicio.class);
    private static final ZoneId ZONA_CHILE = ZoneId.of("America/Santiago");

    /** Maximo de unidades de un mismo servicio por compra (tambien evita desbordes en el total). */
    public static final int MAXIMO_POR_SERVICIO = 99;

    public static final String MOTIVO_ADMIN = "Rechazada por el administrador.";

    /** Largo de la columna motivo. */
    private static final int LARGO_MOTIVO = 255;

    private final BoletaRepositorio boletaRepositorio;
    private final ProductoRepositorio productoRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;

    public BoletaServicio(BoletaRepositorio boletaRepositorio, ProductoRepositorio productoRepositorio,
                          UsuarioRepositorio usuarioRepositorio) {
        this.boletaRepositorio = boletaRepositorio;
        this.productoRepositorio = productoRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
    }

    /** Un Cliente solo ve sus boletas; Administrador y Vendedor ven todas (o las de un usuario). */
    @Transactional(readOnly = true)
    public List<BoletaResponse> listar(UsuarioSesion sesion, Long usuarioId) {
        List<Boleta> boletas;
        if (sesion.esCliente()) {
            boletas = boletaRepositorio.findByUsuarioIdOrderByNumeroAsc(sesion.id());
        } else if (usuarioId != null) {
            boletas = boletaRepositorio.findByUsuarioIdOrderByNumeroAsc(usuarioId);
        } else {
            boletas = boletaRepositorio.findAllByOrderByNumeroAsc();
        }
        return boletas.stream().map(BoletaResponse::desde).toList();
    }

    @Transactional(readOnly = true)
    public BoletaResponse obtener(Long id, UsuarioSesion sesion) {
        Boleta boleta = buscar(id);
        if (sesion.esCliente() && !boleta.getUsuario().getId().equals(sesion.id())) {
            throw new AccessDeniedException("Solo puedes ver tus propias boletas.");
        }
        return BoletaResponse.desde(boleta);
    }

    /**
     * Registra una compra, igual que el checkout del frontend:
     * - Si falta stock o la tarjeta es la de prueba que rechaza, la boleta queda "Rechazada"
     *   con su motivo y NO se descuenta stock (el frontend muestra /compra/error/{id}).
     * - Si todo esta bien, queda "Pagada" y se descuenta el stock.
     * Los precios y el total se calculan aqui con el precio vigente de cada producto.
     */
    @Transactional
    public BoletaResponse crear(BoletaRequest datos, UsuarioSesion sesion) {
        long inicio = System.currentTimeMillis();

        String tarjeta = datos.tarjeta() == null ? "" : datos.tarjeta().replaceAll("\\s", "");
        if (!tarjeta.matches("\\d{16}")) {
            throw new ReglaNegocioException("tarjeta", "La tarjeta debe tener 16 números.");
        }
        Map<Long, Integer> cantidades = sumarCantidades(datos.items());

        Usuario usuario = usuarioRepositorio.findById(sesion.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario de la sesión."));
        Map<Long, Producto> productos = bloquearProductos(cantidades.keySet());

        Boleta boleta = new Boleta();
        List<String> faltantes = new ArrayList<>();
        int total = 0;
        for (Map.Entry<Long, Integer> linea : cantidades.entrySet()) {
            Producto producto = productos.get(linea.getKey());
            int cantidad = linea.getValue();
            int precio = producto.precioVigente();
            boleta.agregarDetalle(new DetalleBoleta(producto, producto.getNombre(), precio, cantidad));
            total = sumarAlTotal(total, precio, cantidad);
            if (producto.getStock() < cantidad) {
                faltantes.add(producto.getNombre());
            }
        }

        String motivo = "";
        if (!faltantes.isEmpty()) {
            motivo = recortar("No quedan cupos suficientes de: " + String.join(", ", faltantes) + ".");
        } else if (TARJETA_RECHAZADA.equals(tarjeta)) {
            motivo = "El banco rechazó la tarjeta.";
        }
        boolean aprobada = motivo.isEmpty();

        if (aprobada) {
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                Producto producto = detalle.getProducto();
                producto.setStock(producto.getStock() - detalle.getCantidad());
            }
        }

        boleta.setFecha(LocalDate.now(ZONA_CHILE));
        boleta.setUsuario(usuario);
        boleta.setEstado(aprobada ? Boleta.PAGADA : Boleta.RECHAZADA);
        boleta.setMotivo(motivo);
        boleta.setCliente(datos.cliente().aEntidad());
        boleta.setTotal(total);
        Boleta guardada = boletaRepositorio.save(boleta);
        // El id lo da la base al insertar; el numero sale de el y se guarda al cerrar la transaccion
        guardada.setNumero(Boleta.numeroParaId(guardada.getId()));

        log.info("Boleta {} creada: usuario={}, estado={}, items={}, total={}, {} ms", guardada.getNumero(),
                usuario.getId(), guardada.getEstado(), cantidades.size(), total, System.currentTimeMillis() - inicio);
        return BoletaResponse.desde(guardada);
    }

    /**
     * Cambia el estado, moviendo el stock igual que el panel del frontend:
     * - pasar a "Rechazada" devuelve los cupos;
     * - salir de "Rechazada" los vuelve a descontar (409 si ya no alcanzan).
     */
    @Transactional
    public BoletaResponse cambiarEstado(Long id, String nuevoEstado) {
        Boleta boleta = buscarBloqueada(id);
        boolean estabaRechazada = Boleta.RECHAZADA.equals(boleta.getEstado());
        boolean quedaRechazada = Boleta.RECHAZADA.equals(nuevoEstado);

        if (!estabaRechazada && quedaRechazada) {
            devolverStock(boleta);
            boleta.setMotivo(MOTIVO_ADMIN);
        }
        if (estabaRechazada && !quedaRechazada) {
            Map<Long, Producto> productos = bloquearProductos(idsDeProductos(boleta));
            List<String> faltantes = new ArrayList<>();
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                Producto producto = productos.get(detalle.getProducto().getId());
                if (producto.getStock() < detalle.getCantidad()) {
                    faltantes.add(producto.getNombre());
                }
            }
            if (!faltantes.isEmpty()) {
                throw new ConflictoException("No hay cupos suficientes para reactivar la boleta: " + String.join(", ", faltantes) + ".");
            }
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                Producto producto = productos.get(detalle.getProducto().getId());
                producto.setStock(producto.getStock() - detalle.getCantidad());
            }
            boleta.setMotivo("");
        }

        boleta.setEstado(nuevoEstado);
        log.info("Boleta {} cambia de estado a {}", boleta.getNumero(), nuevoEstado);
        return BoletaResponse.desde(boleta);
    }

    /**
     * Borra la boleta y sus detalles. Si no estaba Rechazada, sus cupos estaban
     * descontados, asi que se devuelven al stock.
     */
    @Transactional
    public void eliminar(Long id) {
        Boleta boleta = buscarBloqueada(id);
        if (!Boleta.RECHAZADA.equals(boleta.getEstado())) {
            devolverStock(boleta);
        }
        boletaRepositorio.delete(boleta);
        log.info("Boleta {} eliminada (estado {})", boleta.getNumero(), boleta.getEstado());
    }

    private void devolverStock(Boleta boleta) {
        Map<Long, Producto> productos = bloquearProductos(idsDeProductos(boleta));
        for (DetalleBoleta detalle : boleta.getDetalles()) {
            Producto producto = productos.get(detalle.getProducto().getId());
            producto.setStock(producto.getStock() + detalle.getCantidad());
        }
    }

    /** Valida cada item y junta las cantidades si el mismo producto viene dos veces. */
    private Map<Long, Integer> sumarCantidades(List<ItemBoletaRequest> items) {
        if (items == null || items.isEmpty()) {
            throw new ReglaNegocioException("items", "El carrito está vacío.");
        }
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (ItemBoletaRequest item : items) {
            if (item == null || item.productoId() == null) {
                throw new ReglaNegocioException("items", "Cada ítem debe indicar su productoId.");
            }
            if (item.cantidad() == null || item.cantidad() <= 0) {
                throw new ReglaNegocioException("items", "La cantidad de cada servicio debe ser mayor a 0.");
            }
            int anterior = cantidades.getOrDefault(item.productoId(), 0);
            int suma;
            try {
                suma = Math.addExact(anterior, item.cantidad());
            } catch (ArithmeticException e) {
                suma = Integer.MAX_VALUE;
            }
            if (suma > MAXIMO_POR_SERVICIO) {
                throw new ReglaNegocioException("items",
                        "Se pueden comprar hasta " + MAXIMO_POR_SERVICIO + " unidades de cada servicio.");
            }
            cantidades.put(item.productoId(), suma);
        }
        return cantidades;
    }

    /** total + precio * cantidad, con 400 si el resultado no cabe en un int. */
    private int sumarAlTotal(int total, int precio, int cantidad) {
        try {
            return Math.addExact(total, Math.multiplyExact(precio, cantidad));
        } catch (ArithmeticException e) {
            throw new ReglaNegocioException("items", "El total de la compra es demasiado grande.");
        }
    }

    private String recortar(String texto) {
        return texto.length() <= LARGO_MOTIVO ? texto : texto.substring(0, LARGO_MOTIVO - 3) + "...";
    }

    /**
     * Lee y bloquea los productos (SELECT ... FOR UPDATE) en orden de id,
     * para que dos compras simultaneas no se bloqueen entre si (deadlock).
     */
    private Map<Long, Producto> bloquearProductos(Iterable<Long> ids) {
        TreeSet<Long> ordenados = new TreeSet<>();
        ids.forEach(ordenados::add);
        Map<Long, Producto> productos = new HashMap<>();
        for (Long id : ordenados) {
            Producto producto = productoRepositorio.buscarParaActualizarStock(id)
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe el servicio con id " + id + "."));
            productos.put(id, producto);
        }
        return productos;
    }

    private List<Long> idsDeProductos(Boleta boleta) {
        return boleta.getDetalles().stream().map(d -> d.getProducto().getId()).toList();
    }

    private Boleta buscarBloqueada(Long id) {
        return boletaRepositorio.buscarParaActualizar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la boleta con id " + id + "."));
    }

    private Boleta buscar(Long id) {
        return boletaRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la boleta con id " + id + "."));
    }
}
