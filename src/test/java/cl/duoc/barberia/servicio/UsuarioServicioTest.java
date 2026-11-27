package cl.duoc.barberia.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.barberia.dto.RegistroRequest;
import cl.duoc.barberia.dto.UsuarioRequest;
import cl.duoc.barberia.dto.UsuarioResponse;
import cl.duoc.barberia.excepcion.ConflictoException;
import cl.duoc.barberia.excepcion.ReglaNegocioException;
import cl.duoc.barberia.modelo.Usuario;
import cl.duoc.barberia.repositorio.BoletaRepositorio;
import cl.duoc.barberia.repositorio.UsuarioRepositorio;
import cl.duoc.barberia.seguridad.UsuarioSesion;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Pruebas unitarias de las reglas de usuarios, con los repositorios simulados (Mockito). */
@ExtendWith(MockitoExtension.class)
class UsuarioServicioTest {

    @Mock
    private UsuarioRepositorio usuarioRepositorio;
    @Mock
    private BoletaRepositorio boletaRepositorio;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioServicio usuarioServicio;

    @Test
    void registroConRunInvalidoEsRechazado() {
        ReglaNegocioException error = assertThrows(ReglaNegocioException.class,
                () -> usuarioServicio.registrar(registro("123456789", "nuevo@gmail.com")));

        assertEquals("run", error.getCampo());
        verify(usuarioRepositorio, never()).save(any());
    }

    @Test
    void registroConCorreoDuplicadoDaConflicto() {
        when(usuarioRepositorio.existsByCorreo("cliente@gmail.com")).thenReturn(true);

        assertThrows(ConflictoException.class,
                () -> usuarioServicio.registrar(registro("111111111", "Cliente@Gmail.com")));
        verify(usuarioRepositorio, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void registroValidoCreaClienteConClaveCifrada() {
        when(passwordEncoder.encode("clave1")).thenReturn("hash-bcrypt");
        when(usuarioRepositorio.save(any(Usuario.class))).thenAnswer(invocacion -> {
            Usuario usuario = invocacion.getArgument(0);
            usuario.setId(10L);
            return usuario;
        });

        UsuarioResponse creado = usuarioServicio.registrar(registro("19.011.02-k", "Nuevo@Gmail.com"));

        assertEquals(Usuario.CLIENTE, creado.tipo());
        assertEquals("1901102K", creado.run());
        assertEquals("nuevo@gmail.com", creado.correo());
        verify(usuarioRepositorio).save(argThat(u -> "hash-bcrypt".equals(u.getClave())));
    }

    @Test
    void clienteNoPuedeCambiarseElTipo() {
        Usuario guardado = new Usuario();
        guardado.setId(3L);
        guardado.setTipo(Usuario.CLIENTE);
        when(usuarioRepositorio.findById(3L)).thenReturn(Optional.of(guardado));
        UsuarioSesion sesion = new UsuarioSesion(3L, "cliente@gmail.com", Usuario.CLIENTE);

        UsuarioResponse editado = usuarioServicio.actualizar(3L, edicion(Usuario.ADMINISTRADOR), sesion);

        assertEquals(Usuario.CLIENTE, editado.tipo());
    }

    @Test
    void clienteNoPuedeEditarAOtroUsuario() {
        UsuarioSesion sesion = new UsuarioSesion(3L, "cliente@gmail.com", Usuario.CLIENTE);

        assertThrows(AccessDeniedException.class, () -> usuarioServicio.actualizar(4L, edicion(null), sesion));
    }

    @Test
    void noSeBorraUnUsuarioConBoletas() {
        Usuario guardado = new Usuario();
        guardado.setId(4L);
        guardado.setNombre("Javiera");
        when(usuarioRepositorio.findById(4L)).thenReturn(Optional.of(guardado));
        when(boletaRepositorio.existsByUsuarioId(4L)).thenReturn(true);
        UsuarioSesion admin = new UsuarioSesion(1L, "admin@duoc.cl", Usuario.ADMINISTRADOR);

        assertThrows(ConflictoException.class, () -> usuarioServicio.eliminar(4L, admin));
        verify(usuarioRepositorio, never()).delete(any());
    }

    @Test
    void adminNoPuedeCambiarSuPropioTipo() {
        Usuario admin = new Usuario();
        admin.setId(1L);
        admin.setTipo(Usuario.ADMINISTRADOR);
        when(usuarioRepositorio.findById(1L)).thenReturn(Optional.of(admin));
        UsuarioSesion sesion = new UsuarioSesion(1L, "admin@duoc.cl", Usuario.ADMINISTRADOR);

        assertThrows(ConflictoException.class, () -> usuarioServicio.actualizar(1L, edicion(Usuario.CLIENTE), sesion));
        assertEquals(Usuario.ADMINISTRADOR, admin.getTipo());
    }

    @Test
    void noSePuedeDejarElSistemaSinAdministradores() {
        // Caso real: un admin ya degradado cuyo access token todavia dice Administrador (dura 15 min)
        Usuario ultimoAdmin = new Usuario();
        ultimoAdmin.setId(1L);
        ultimoAdmin.setTipo(Usuario.ADMINISTRADOR);
        when(usuarioRepositorio.findById(1L)).thenReturn(Optional.of(ultimoAdmin));
        when(usuarioRepositorio.countByTipo(Usuario.ADMINISTRADOR)).thenReturn(1L);
        UsuarioSesion otro = new UsuarioSesion(5L, "otro@duoc.cl", Usuario.ADMINISTRADOR);

        assertThrows(ConflictoException.class, () -> usuarioServicio.actualizar(1L, edicion(Usuario.VENDEDOR), otro));
        assertThrows(ConflictoException.class, () -> usuarioServicio.eliminar(1L, otro));
        verify(usuarioRepositorio, never()).delete(any());
    }

    @Test
    void cambiarLaClaveSubeLaVersionDeTokens() {
        Usuario guardado = new Usuario();
        guardado.setId(3L);
        guardado.setTipo(Usuario.CLIENTE);
        when(usuarioRepositorio.findById(3L)).thenReturn(Optional.of(guardado));
        when(passwordEncoder.encode("nueva1")).thenReturn("hash");
        UsuarioSesion sesion = new UsuarioSesion(3L, "cliente@gmail.com", Usuario.CLIENTE);
        UsuarioRequest conClave = new UsuarioRequest("111111111", "Matías", "González Rojas", "cliente@gmail.com",
                "nueva1", null, null, "Valparaíso", "Viña del Mar", "Calle 5 Norte 220");

        usuarioServicio.actualizar(3L, conClave, sesion);

        assertEquals(1, guardado.getVersionToken());
    }

    private RegistroRequest registro(String run, String correo) {
        return new RegistroRequest(run, "Nuevo", "Cliente Prueba", correo, "clave1", null,
                "Región Metropolitana", "Santiago", "Calle 123");
    }

    private UsuarioRequest edicion(String tipo) {
        return new UsuarioRequest("111111111", "Matías", "González Rojas", "cliente@gmail.com", "", tipo, null,
                "Valparaíso", "Viña del Mar", "Calle 5 Norte 220");
    }
}
