package cl.duoc.barberia.repositorio;

import cl.duoc.barberia.modelo.Boleta;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoletaRepositorio extends JpaRepository<Boleta, Long> {

    List<Boleta> findAllByOrderByNumeroAsc();

    List<Boleta> findByUsuarioIdOrderByNumeroAsc(Long usuarioId);

    boolean existsByUsuarioId(Long usuarioId);

    /**
     * Lee la boleta bloqueando su fila (SELECT ... FOR UPDATE) hasta el fin de la transaccion.
     * Asi dos cambios de estado al mismo tiempo no mueven el stock dos veces.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Boleta b where b.id = :id")
    Optional<Boleta> buscarParaActualizar(@Param("id") Long id);
}
