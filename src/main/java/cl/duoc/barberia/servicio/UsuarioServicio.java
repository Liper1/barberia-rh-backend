package cl.duoc.barberia.servicio;

import cl.duoc.barberia.dto.RegistroRequest;
import cl.duoc.barberia.dto.UsuarioRequest;
import cl.duoc.barberia.dto.UsuarioResponse;
import cl.duoc.barberia.excepcion.ConflictoException;
import cl.duoc.barberia.excepcion.RecursoNoEncontradoException;
import cl.duoc.barberia.excepcion.ReglaNegocioException;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.BoletaRepositorio;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import cl.duoc.barberia.util.ValidadorRun;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioServicio {

    private final UsuarioRepositorio usuarioRepositorio;
    private final BoletaRepositorio boletaRepositorio;
    private final PasswordEncoder passwordEncoder;

    public UsuarioServicio(UsuarioRepositorio usuarioRepositorio, BoletaRepositorio boletaRepositorio,
                           PasswordEncoder passwordEncoder) {
        this.usuarioRepositorio = usuarioRepositorio;
        this.boletaRepositorio = boletaRepositorio;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarioRepositorio.findAll(Sort.by("id")).stream().map(UsuarioResponse::desde).toList();
    }

    /** Un Administrador ve a cualquiera; los demas solo a si mismos. */
    @Transactional(readOnly = true)
    public UsuarioResponse obtener(Long id, UsuarioSesion sesion) {
        verificarAdminOMismoUsuario(id, sesion);
        return UsuarioResponse.desde(buscar(id));
    }

    /** Creacion desde el panel (Administrador): puede elegir el tipo. */
    @Transactional
    public UsuarioResponse crear(UsuarioRequest datos) {
        if (datos.clave() == null || datos.clave().isBlank()) {
            throw new ReglaNegocioException("clave", "La contraseña es obligatoria.");
        }
        String tipo = datos.tipo() != null ? datos.tipo() : Usuario.CLIENTE;
        Usuario usuario = new Usuario();
        usuario.setTipo(tipo);
        copiarDatos(datos.run(), datos.nombre(), datos.apellidos(), datos.correo(), datos.fechaNacimiento(),
                datos.region(), datos.comuna(), datos.direccion(), usuario);
        usuario.setClave(passwordEncoder.encode(datos.clave()));
        return UsuarioResponse.desde(usuarioRepositorio.save(usuario));
    }

    /** Registro publico desde la tienda: siempre crea un Cliente. */
    @Transactional
    public UsuarioResponse registrar(RegistroRequest datos) {
        Usuario usuario = new Usuario();
        usuario.setTipo(Usuario.CLIENTE);
        copiarDatos(datos.run(), datos.nombre(), datos.apellidos(), datos.correo(), datos.fechaNacimiento(),
                datos.region(), datos.comuna(), datos.direccion(), usuario);
        usuario.setClave(passwordEncoder.encode(datos.clave()));
        return UsuarioResponse.desde(usuarioRepositorio.save(usuario));
    }

    /**
     * Edita un usuario. Un cliente solo puede editar su propio perfil y no puede cambiar su tipo.
     * Si la clave viene vacia, se mantiene la actual.
     */
    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest datos, UsuarioSesion sesion) {
        verificarAdminOMismoUsuario(id, sesion);
        Usuario usuario = buscar(id);
        if (sesion.esAdmin() && datos.tipo() != null && !datos.tipo().equals(usuario.getTipo())) {
            verificarCambioDeTipo(usuario, sesion);
        }
        copiarDatos(datos.run(), datos.nombre(), datos.apellidos(), datos.correo(), datos.fechaNacimiento(),
                datos.region(), datos.comuna(), datos.direccion(), usuario);
        if (datos.clave() != null && !datos.clave().isBlank()) {
            usuario.setClave(passwordEncoder.encode(datos.clave()));
            // Al cambiar la clave se cierran las demas sesiones: los refresh token anteriores dejan de servir
            usuario.setVersionToken(usuario.getVersionToken() + 1);
        }
        if (sesion.esAdmin() && datos.tipo() != null) {
            usuario.setTipo(datos.tipo());
        }
        return UsuarioResponse.desde(usuario);
    }

    @Transactional
    public void eliminar(Long id, UsuarioSesion sesion) {
        Usuario usuario = buscar(id);
        if (id.equals(sesion.id())) {
            throw new ConflictoException("No puedes eliminar tu propia cuenta.");
        }
        verificarQueNoEsElUltimoAdmin(usuario);
        if (boletaRepositorio.existsByUsuarioId(id)) {
            throw new ConflictoException("No se puede eliminar a " + usuario.getNombre() + " porque tiene boletas registradas.");
        }
        usuarioRepositorio.delete(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscar(Long id) {
        return usuarioRepositorio.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id + "."));
    }

    /** Valida RUN y correo unico, y copia los datos comunes a la entidad. */
    private void copiarDatos(String run, String nombre, String apellidos, String correo, LocalDate fechaNacimiento,
                             String region, String comuna, String direccion, Usuario usuario) {
        String runLimpio = ValidadorRun.limpiar(run);
        if (!ValidadorRun.esValido(runLimpio) || runLimpio.length() > 9) {
            throw new ReglaNegocioException("run", "El RUN no es válido. Escríbelo sin puntos ni guion, por ejemplo 1901102K.");
        }
        String correoLimpio = correo.trim().toLowerCase();

        boolean esNuevo = usuario.getId() == null;
        boolean correoRepetido = esNuevo
                ? usuarioRepositorio.existsByCorreo(correoLimpio)
                : usuarioRepositorio.existsByCorreoAndIdNot(correoLimpio, usuario.getId());
        if (correoRepetido) {
            throw new ConflictoException("El correo " + correoLimpio + " ya está registrado.");
        }
        boolean runRepetido = esNuevo
                ? usuarioRepositorio.existsByRun(runLimpio)
                : usuarioRepositorio.existsByRunAndIdNot(runLimpio, usuario.getId());
        if (runRepetido) {
            throw new ConflictoException("El RUN " + runLimpio + " ya está registrado.");
        }

        usuario.setRun(runLimpio);
        usuario.setCorreo(correoLimpio);
        usuario.setNombre(nombre.trim());
        usuario.setApellidos(apellidos.trim());
        usuario.setFechaNacimiento(fechaNacimiento);
        usuario.setRegion(region);
        usuario.setComuna(comuna);
        usuario.setDireccion(direccion.trim());
    }

    /** Un Administrador no puede cambiar su propio tipo ni dejar el sistema sin Administradores. */
    private void verificarCambioDeTipo(Usuario usuario, UsuarioSesion sesion) {
        if (usuario.getId().equals(sesion.id())) {
            throw new ConflictoException("No puedes cambiar tu propio tipo de usuario.");
        }
        verificarQueNoEsElUltimoAdmin(usuario);
    }

    private void verificarQueNoEsElUltimoAdmin(Usuario usuario) {
        if (Usuario.ADMINISTRADOR.equals(usuario.getTipo()) && usuarioRepositorio.countByTipo(Usuario.ADMINISTRADOR) <= 1) {
            throw new ConflictoException("Debe quedar al menos un Administrador en el sistema.");
        }
    }

    private void verificarAdminOMismoUsuario(Long id, UsuarioSesion sesion) {
        if (!sesion.esAdmin() && !id.equals(sesion.id())) {
            throw new AccessDeniedException("Solo puedes ver o editar tu propio perfil.");
        }
    }
}
