package cl.duoc.barberia.repositorio;

import cl.duoc.barberia.modelo.Boleta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface BoletaRepositorio extends JpaRepository<Boleta, Long> {

    List<Boleta> findAllByOrderByNumeroAsc();

    List<Boleta> findByUsuarioIdOrderByNumeroAsc(Long usuarioId);

    boolean existsByUsuarioId(Long usuarioId);

    /** Numero mas alto usado; 10000 si todavia no hay boletas. */
    @Query("select coalesce(max(b.numero), 10000) from Boleta b")
    Integer buscarUltimoNumero();
}
