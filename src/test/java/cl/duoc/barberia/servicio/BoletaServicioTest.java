package cl.duoc.barberia.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.barberia.dto.BoletaRequest;
import cl.duoc.barberia.dto.BoletaResponse;
import cl.duoc.barberia.dto.DatosClienteDto;
import cl.duoc.barberia.dto.ItemBoletaRequest;
import cl.duoc.barberia.excepcion.ConflictoException;
import cl.duoc.barberia.excepcion.RecursoNoEncontradoException;
import cl.duoc.barberia.excepcion.ReglaNegocioException;
import cl.duoc.barberia.modelo.Boleta;
import cl.duoc.barberia.modelo.Categoria;
import cl.duoc.barberia.modelo.DetalleBoleta;
import cl.duoc.barberia.modelo.Producto;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.BoletaRepositorio;
import cl.duoc.barberia.repositorio.ProductoRepositorio;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

/** Pruebas unitarias de la logica de compras, con los repositorios simulados (Mockito). */
@ExtendWith(MockitoExtension.class)
class BoletaServicioTest {

    private static final String TARJETA_OK = "4111 1111 1111 1111";

    @Mock
    private BoletaRepositorio boletaRepositorio;
    @Mock
    private ProductoRepositorio productoRepositorio;
    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @InjectMocks
    private BoletaServicio boletaServicio;

    private final UsuarioSesion sesionCliente = new UsuarioSesion(3L, "cliente@gmail.com", Usuario.CLIENTE);
    private Usuario cliente;
    private Producto corte;
    private Producto corteBarba;

    @BeforeEach
    void preparar() {
        cliente = new Usuario();
        cliente.setId(3L);
        cliente.setTipo(Usuario.CLIENTE);

        Categoria cortes = new Categoria("Cortes", "", "");
        corte = producto(1L, "Corte de cabello", 5000, null, 10, cortes);
        corteBarba = producto(3L, "Corte + barba", 10000, 8990, 2, cortes);
    }

    @Test
    void compraAprobadaDescuentaStockYCalculaTotalConPrecioOferta() {
        prepararCompra();
        when(productoRepositorio.buscarParaActualizarStock(3L)).thenReturn(Optional.of(corteBarba));

        BoletaResponse boleta = boletaServicio.crear(
                compra(TARJETA_OK, new ItemBoletaRequest(1L, 2), new ItemBoletaRequest(3L, 1)), sesionCliente);

        assertEquals(Boleta.PAGADA, boleta.estado());
        assertEquals(2 * 5000 + 8990, boleta.total());
        assertEquals(8990, boleta.items().get(1).precio(), "debe cobrar el precio de oferta");
        assertEquals(8, corte.getStock());
        assertEquals(1, corteBarba.getStock());
        assertEquals(10100, boleta.numero(), "numero = 10000 + id");
    }

    @Test
    void stockInsuficienteDejaLaBoletaRechazadaSinDescontar() {
        prepararCompra();
        when(productoRepositorio.buscarParaActualizarStock(3L)).thenReturn(Optional.of(corteBarba));

        BoletaResponse boleta = boletaServicio.crear(
                compra(TARJETA_OK, new ItemBoletaRequest(1L, 1), new ItemBoletaRequest(3L, 5)), sesionCliente);

        assertEquals(Boleta.RECHAZADA, boleta.estado());
        assertTrue(boleta.motivo().contains("Corte + barba"));
        assertEquals(10, corte.getStock());
        assertEquals(2, corteBarba.getStock());
    }

    @Test
    void tarjetaDePruebaEsRechazadaSinDescontarStock() {
        prepararCompra();

        BoletaResponse boleta = boletaServicio.crear(
                compra("4000 0000 0000 0002", new ItemBoletaRequest(1L, 1)), sesionCliente);

        assertEquals(Boleta.RECHAZADA, boleta.estado());
        assertEquals("El banco rechazó la tarjeta.", boleta.motivo());
        assertEquals(10, corte.getStock());
    }

    @Test
    void mismoProductoDosVecesSumaLasCantidades() {
        prepararCompra();

        BoletaResponse boleta = boletaServicio.crear(
                compra(TARJETA_OK, new ItemBoletaRequest(1L, 1), new ItemBoletaRequest(1L, 2)), sesionCliente);

        assertEquals(1, boleta.items().size());
        assertEquals(3, boleta.items().get(0).cantidad());
        assertEquals(7, corte.getStock());
    }

    @Test
    void cantidadCeroEsRechazada() {
        assertThrows(ReglaNegocioException.class,
                () -> boletaServicio.crear(compra(TARJETA_OK, new ItemBoletaRequest(1L, 0)), sesionCliente));
        verify(boletaRepositorio, never()).save(any());
    }

    @Test
    void cantidadesGigantesDelMismoProductoNoDesbordan() {
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class, () -> boletaServicio.crear(
                compra(TARJETA_OK, new ItemBoletaRequest(1L, Integer.MAX_VALUE), new ItemBoletaRequest(1L, Integer.MAX_VALUE)),
                sesionCliente));
        assertEquals("items", error.getCampo());
        verify(boletaRepositorio, never()).save(any());
    }

    @Test
    void masDe99UnidadesSumandoItemsEsRechazado() {
        assertThrows(ReglaNegocioException.class, () -> boletaServicio.crear(
                compra(TARJETA_OK, new ItemBoletaRequest(1L, 60), new ItemBoletaRequest(1L, 40)), sesionCliente));
    }

    @Test
    void motivoLargoSeRecortaA255() {
        prepararCompra();
        corte.setNombre("X".repeat(300));
        corte.setStock(0);

        BoletaResponse boleta = boletaServicio.crear(compra(TARJETA_OK, new ItemBoletaRequest(1L, 1)), sesionCliente);

        assertEquals(Boleta.RECHAZADA, boleta.estado());
        assertEquals(255, boleta.motivo().length());
    }

    @Test
    void productoInexistenteLanza404() {
        when(usuarioRepositorio.findById(3L)).thenReturn(Optional.of(cliente));
        when(productoRepositorio.buscarParaActualizarStock(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> boletaServicio.crear(compra(TARJETA_OK, new ItemBoletaRequest(99L, 1)), sesionCliente));
        verify(boletaRepositorio, never()).save(any());
    }

    @Test
    void pasarARechazadaDevuelveElStock() {
        Boleta boleta = boletaGuardada(Boleta.PAGADA, corte, 4);
        when(boletaRepositorio.buscarParaActualizar(50L)).thenReturn(Optional.of(boleta));
        when(productoRepositorio.buscarParaActualizarStock(1L)).thenReturn(Optional.of(corte));

        boletaServicio.cambiarEstado(50L, Boleta.RECHAZADA);

        assertEquals(14, corte.getStock());
        assertEquals(Boleta.RECHAZADA, boleta.getEstado());
        assertEquals(BoletaServicio.MOTIVO_ADMIN, boleta.getMotivo());
    }

    @Test
    void salirDeRechazadaConStockSuficienteVuelveADescontar() {
        Boleta boleta = boletaGuardada(Boleta.RECHAZADA, corte, 4);
        boleta.setMotivo("El banco rechazó la tarjeta.");
        when(boletaRepositorio.buscarParaActualizar(50L)).thenReturn(Optional.of(boleta));
        when(productoRepositorio.buscarParaActualizarStock(1L)).thenReturn(Optional.of(corte));

        BoletaResponse respuesta = boletaServicio.cambiarEstado(50L, Boleta.PAGADA);

        assertEquals(6, corte.getStock());
        assertEquals(Boleta.PAGADA, respuesta.estado());
        assertEquals("", respuesta.motivo());
    }

    @Test
    void eliminarBoletaPagadaDevuelveElStock() {
        Boleta boleta = boletaGuardada(Boleta.PAGADA, corte, 3);
        when(boletaRepositorio.buscarParaActualizar(50L)).thenReturn(Optional.of(boleta));
        when(productoRepositorio.buscarParaActualizarStock(1L)).thenReturn(Optional.of(corte));

        boletaServicio.eliminar(50L);

        assertEquals(13, corte.getStock());
        verify(boletaRepositorio).delete(boleta);
    }

    @Test
    void eliminarBoletaRechazadaNoTocaElStock() {
        Boleta boleta = boletaGuardada(Boleta.RECHAZADA, corte, 3);
        when(boletaRepositorio.buscarParaActualizar(50L)).thenReturn(Optional.of(boleta));

        boletaServicio.eliminar(50L);

        assertEquals(10, corte.getStock());
        verify(productoRepositorio, never()).buscarParaActualizarStock(any());
    }

    @Test
    void reactivarSinStockSuficienteDaConflicto() {
        Boleta boleta = boletaGuardada(Boleta.RECHAZADA, corteBarba, 5);
        when(boletaRepositorio.buscarParaActualizar(50L)).thenReturn(Optional.of(boleta));
        when(productoRepositorio.buscarParaActualizarStock(3L)).thenReturn(Optional.of(corteBarba));

        assertThrows(ConflictoException.class, () -> boletaServicio.cambiarEstado(50L, Boleta.PAGADA));
        assertEquals(2, corteBarba.getStock());
    }

    @Test
    void clienteNoPuedeVerBoletaDeOtro() {
        Usuario otro = new Usuario();
        otro.setId(4L);
        Boleta ajena = boletaGuardada(Boleta.PAGADA, corte, 1);
        ajena.setUsuario(otro);
        when(boletaRepositorio.findById(50L)).thenReturn(Optional.of(ajena));

        assertThrows(AccessDeniedException.class, () -> boletaServicio.obtener(50L, sesionCliente));
    }

    // ---------- ayudas ----------

    private void prepararCompra() {
        when(usuarioRepositorio.findById(3L)).thenReturn(Optional.of(cliente));
        when(productoRepositorio.buscarParaActualizarStock(1L)).thenReturn(Optional.of(corte));
        when(boletaRepositorio.save(any(Boleta.class))).thenAnswer(invocacion -> {
            Boleta boleta = invocacion.getArgument(0);
            boleta.setId(100L);
            return boleta;
        });
    }

    private BoletaRequest compra(String tarjeta, ItemBoletaRequest... items) {
        DatosClienteDto datos = new DatosClienteDto("Matías", "González Rojas", "cliente@gmail.com", "Valparaíso",
                "Viña del Mar", "Calle 5 Norte 220", "", "");
        return new BoletaRequest(datos, List.of(items), tarjeta);
    }

    private Producto producto(Long id, String nombre, int precio, Integer oferta, int stock, Categoria categoria) {
        Producto producto = new Producto();
        producto.setId(id);
        producto.setNombre(nombre);
        producto.setPrecio(precio);
        producto.setPrecioOferta(oferta);
        producto.setStock(stock);
        producto.setStockCritico(1);
        producto.setCategoria(categoria);
        return producto;
    }

    private Boleta boletaGuardada(String estado, Producto producto, int cantidad) {
        Boleta boleta = new Boleta();
        boleta.setId(50L);
        boleta.setNumero(10050);
        boleta.setEstado(estado);
        boleta.setUsuario(cliente);
        boleta.setCliente(compra(TARJETA_OK).cliente().aEntidad());
        boleta.agregarDetalle(new DetalleBoleta(producto, producto.getNombre(), producto.precioVigente(), cantidad));
        boleta.setTotal(producto.precioVigente() * cantidad);
        return boleta;
    }
}
