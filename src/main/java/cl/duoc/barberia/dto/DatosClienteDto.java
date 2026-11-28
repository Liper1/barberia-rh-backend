package cl.duoc.barberia.dto;

import cl.duoc.barberia.modelo.DatosCliente;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos del cliente que se escriben en el checkout (objeto "cliente" de la orden). */
public record DatosClienteDto(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 50, message = "El nombre puede tener hasta 50 caracteres.")
        String nombre,

        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 100, message = "Los apellidos pueden tener hasta 100 caracteres.")
        String apellidos,

        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 100, message = "El correo puede tener hasta 100 caracteres.")
        @Pattern(regexp = Patrones.CORREO, flags = Pattern.Flag.CASE_INSENSITIVE, message = Patrones.MENSAJE_CORREO)
        String correo,

        @NotBlank(message = "La región es obligatoria.")
        @Size(max = 100, message = "La región puede tener hasta 100 caracteres.")
        String region,

        @NotBlank(message = "La comuna es obligatoria.")
        @Size(max = 100, message = "La comuna puede tener hasta 100 caracteres.")
        String comuna,

        @NotBlank(message = "La calle y el número son obligatorios.")
        @Size(max = 300, message = "La calle puede tener hasta 300 caracteres.")
        String calle,

        @Size(max = 100, message = "El departamento puede tener hasta 100 caracteres.")
        String departamento,

        @Size(max = 500, message = "Las indicaciones pueden tener hasta 500 caracteres.")
        String indicaciones) {

    /** Normaliza el correo antes de validarlo y guardarlo. */
    public DatosClienteDto {
        correo = Patrones.normalizarCorreo(correo);
    }

    public DatosCliente aEntidad() {
        DatosCliente cliente = new DatosCliente();
        cliente.setNombre(nombre.trim());
        cliente.setApellidos(apellidos.trim());
        cliente.setCorreo(correo.trim().toLowerCase());
        cliente.setRegion(region);
        cliente.setComuna(comuna);
        cliente.setCalle(calle.trim());
        cliente.setDepartamento(departamento != null ? departamento : "");
        cliente.setIndicaciones(indicaciones != null ? indicaciones : "");
        return cliente;
    }

    public static DatosClienteDto desde(DatosCliente c) {
        return new DatosClienteDto(c.getNombre(), c.getApellidos(), c.getCorreo(), c.getRegion(), c.getComuna(),
                c.getCalle(), c.getDepartamento(), c.getIndicaciones());
    }
}
