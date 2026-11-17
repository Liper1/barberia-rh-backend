package cl.duoc.barberia.repositorio;

import cl.duoc.barberia.modelo.DetalleBoleta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleBoletaRepositorio extends JpaRepository<DetalleBoleta, Long> {

    boolean existsByProductoId(Long productoId);
}
