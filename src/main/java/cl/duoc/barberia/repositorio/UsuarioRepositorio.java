package cl.duoc.barberia.repositorio;

import cl.duoc.barberia.modelo.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoAndIdNot(String correo, Long id);

    boolean existsByRun(String run);

    boolean existsByRunAndIdNot(String run, Long id);

    long countByTipo(String tipo);

    /**
     * Sube versionToken solo si todavia vale versionActual. Devuelve las filas cambiadas:
     * 1 = el refresh token era el vigente; 0 = ya habia sido usado o revocado.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Usuario u set u.versionToken = u.versionToken + 1 where u.id = :id and u.versionToken = :versionActual")
    int rotarVersionToken(@Param("id") Long id, @Param("versionActual") int versionActual);

    /** Sube versionToken sin condicion: invalida todos los refresh token del usuario (logout). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Usuario u set u.versionToken = u.versionToken + 1 where u.id = :id")
    int invalidarTokens(@Param("id") Long id);
}
