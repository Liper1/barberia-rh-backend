package cl.duoc.barberia.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Tabla BOLETA: una compra (en el frontend se llama "orden").
 * Un usuario tiene muchas boletas y una boleta tiene muchos detalles.
 */
@Entity
@Table(name = "boleta")
public class Boleta {

    public static final String PAGADA = "Pagada";
    public static final String ATENDIDA = "Atendida";
    public static final String RECHAZADA = "Rechazada";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Numero visible de la boleta: siempre 10000 + id (10001, 10002, ...).
     * Se asigna justo despues de insertar, dentro de la misma transaccion; por eso la
     * columna admite NULL un instante. Al salir del id, dos compras simultaneas nunca chocan.
     */
    @Column(unique = true)
    private Integer numero;

    @Column(nullable = false)
    private LocalDate fecha;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    /** "Pagada", "Atendida" o "Rechazada". */
    @Column(nullable = false, length = 20)
    private String estado;

    /** Motivo del rechazo; vacio si la compra fue aprobada. */
    @Column(length = 255)
    private String motivo = "";

    @Embedded
    private DatosCliente cliente;

    @Column(nullable = false)
    private Integer total;

    @OneToMany(mappedBy = "boleta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DetalleBoleta> detalles = new ArrayList<>();

    /** Numero que corresponde a un id: 1 -> 10001. */
    public static int numeroParaId(Long id) {
        return Math.toIntExact(10000 + id);
    }

    /** Agrega un detalle y deja enlazados ambos lados de la relacion. */
    public void agregarDetalle(DetalleBoleta detalle) {
        detalle.setBoleta(this);
        detalles.add(detalle);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Integer getNumero() { return numero; }
    public void setNumero(Integer numero) { this.numero = numero; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public DatosCliente getCliente() { return cliente; }
    public void setCliente(DatosCliente cliente) { this.cliente = cliente; }

    public Integer getTotal() { return total; }
    public void setTotal(Integer total) { this.total = total; }

    public List<DetalleBoleta> getDetalles() { return detalles; }
    public void setDetalles(List<DetalleBoleta> detalles) { this.detalles = detalles; }
}
