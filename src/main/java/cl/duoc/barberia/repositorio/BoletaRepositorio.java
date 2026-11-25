package cl.duoc.barberia.repositorio;

import cl.duoc.barberia.modelo.Boleta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoletaRepositorio extends JpaRepository<Boleta, Long> {

    List<Boleta> findAllByOrderByNumeroAsc();

    List<Boleta> findByUsuarioIdOrderByNumeroAsc(Long usuarioId);

    boolean existsByUsuarioId(Long usuarioId);
}
