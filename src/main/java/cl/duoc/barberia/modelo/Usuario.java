package cl.duoc.barberia.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import org.hibernate.annotations.DynamicUpdate;

/**
 * Tabla USUARIO: administradores, vendedores y clientes.
 * La clave se guarda siempre cifrada con BCrypt.
 * Con @DynamicUpdate el UPDATE solo escribe las columnas que cambiaron: asi, editar el perfil
 * no puede pisar version_token si al mismo tiempo se renovo el token o se cerro la sesion.
 */
@DynamicUpdate
@Entity
@Table(name = "usuario")
public class Usuario {

    public static final String ADMINISTRADOR = "Administrador";
    public static final String VENDEDOR = "Vendedor";
    public static final String CLIENTE = "Cliente";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** RUN sin puntos ni guion, por ejemplo 1901102K. */
    @Column(nullable = false, unique = true, length = 9)
    private String run;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 100)
    private String correo;

    /** Hash BCrypt de la clave (nunca la clave en texto plano). */
    @Column(nullable = false, length = 100)
    private String clave;

    /** "Administrador", "Vendedor" o "Cliente". */
    @Column(nullable = false, length = 20)
    private String tipo;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(nullable = false, length = 100)
    private String region;

    @Column(nullable = false, length = 100)
    private String comuna;

    @Column(nullable = false, length = 300)
    private String direccion;

    /**
     * Version de los refresh token del usuario. Cada refresh token lleva la version con
     * que se emitio; al subirla (logout, cambio de clave o renovacion) los anteriores dejan de servir.
     */
    @Column(name = "version_token", nullable = false)
    private int versionToken = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRun() { return run; }
    public void setRun(String run) { this.run = run; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getClave() { return clave; }
    public void setClave(String clave) { this.clave = clave; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public int getVersionToken() { return versionToken; }
    public void setVersionToken(int versionToken) { this.versionToken = versionToken; }
}
