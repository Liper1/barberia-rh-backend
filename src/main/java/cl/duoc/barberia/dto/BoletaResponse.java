package cl.duoc.barberia.dto;

import cl.duoc.barberia.modelo.Boleta;
import java.time.LocalDate;
import java.util.List;

/** Boleta tal como la recibe el frontend (misma forma que las "ordenes" de json-server). */
public record BoletaResponse(
        Long id,
        Integer numero,
        LocalDate fecha,
        Long usuarioId,
        String estado,
        String motivo,
        DatosClienteDto cliente,
        List<ItemBoletaResponse> items,
        Integer total) {

    public static BoletaResponse desde(Boleta b) {
        List<ItemBoletaResponse> items = b.getDetalles().stream().map(ItemBoletaResponse::desde).toList();
        return new BoletaResponse(b.getId(), b.getNumero(), b.getFecha(), b.getUsuario().getId(), b.getEstado(),
                b.getMotivo(), DatosClienteDto.desde(b.getCliente()), items, b.getTotal());
    }
}
