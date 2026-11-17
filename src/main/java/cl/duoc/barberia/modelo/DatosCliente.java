package cl.duoc.barberia.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Datos de contacto que el cliente escribe en el checkout.
 * Se guardan como columnas de la tabla BOLETA (no es otra tabla).
 */
@Embeddable
public class DatosCliente {

    @Column(name = "cliente_nombre", nullable = false, length = 50)
    private String nombre;

    @Column(name = "cliente_apellidos", nullable = false, length = 100)
    private String apellidos;

    @Column(name = "cliente_correo", nullable = false, length = 100)
    private String correo;

    @Column(name = "cliente_region", nullable = false, length = 100)
    private String region;

    @Column(name = "cliente_comuna", nullable = false, length = 100)
    private String comuna;

    @Column(name = "cliente_calle", nullable = false, length = 300)
    private String calle;

    @Column(name = "cliente_departamento", length = 100)
    private String departamento;

    @Column(name = "cliente_indicaciones", length = 500)
    private String indicaciones;

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getComuna() { return comuna; }
    public void setComuna(String comuna) { this.comuna = comuna; }

    public String getCalle() { return calle; }
    public void setCalle(String calle) { this.calle = calle; }

    public String getDepartamento() { return departamento; }
    public void setDepartamento(String departamento) { this.departamento = departamento; }

    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }
}
