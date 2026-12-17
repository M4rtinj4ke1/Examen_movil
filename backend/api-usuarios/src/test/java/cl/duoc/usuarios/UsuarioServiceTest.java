package cl.duoc.usuarios;

import cl.duoc.usuarios.dto.Dtos.CambioClaveRequest;
import cl.duoc.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.usuarios.dto.Dtos.PerfilRequest;
import cl.duoc.usuarios.dto.Dtos.RegistroRequest;
import cl.duoc.usuarios.dto.Dtos.RestablecerRequest;
import cl.duoc.usuarios.exception.AccesoDenegadoException;
import cl.duoc.usuarios.exception.CorreoDuplicadoException;
import cl.duoc.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.usuarios.exception.RecursoNoEncontradoException;
import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.model.Usuario;
import cl.duoc.usuarios.repository.UsuarioRepository;
import cl.duoc.usuarios.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias del servicio: el repositorio se simula con Mockito,
 * así que no se necesita base de datos.
 */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repository;

    // Encoder real con costo bajo (4) para que las pruebas sean rápidas
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UsuarioService service;

    private Usuario admin;
    private Usuario ejecutivo;

    @BeforeEach
    void setUp() {
        service = new UsuarioService(repository, encoder);
        admin = Usuario.builder().id(1).nombre("Admin").correo("admin@agencia.cl")
                .clave(encoder.encode("Demo1234")).rol(Rol.ADMINISTRADOR).activo(true).build();
        ejecutivo = Usuario.builder().id(2).nombre("Eje").correo("eje@agencia.cl")
                .clave(encoder.encode("Demo1234")).rol(Rol.EJECUTIVO).activo(true).build();
        lenient().when(repository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        lenient().when(repository.findById(1)).thenReturn(Optional.of(admin));
        lenient().when(repository.findById(2)).thenReturn(Optional.of(ejecutivo));
    }

    // ---------- Login ----------

    @Test
    void loginCorrectoDevuelveElUsuario() {
        when(repository.findByCorreoIgnoreCase("admin@agencia.cl")).thenReturn(Optional.of(admin));
        assertEquals(1, service.login(new LoginRequest("admin@agencia.cl", "Demo1234")).getId());
    }

    @Test
    void loginConClaveIncorrectaLanza401() {
        when(repository.findByCorreoIgnoreCase("admin@agencia.cl")).thenReturn(Optional.of(admin));
        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("admin@agencia.cl", "otra")));
    }

    @Test
    void loginConCorreoInexistenteLanza401() {
        when(repository.findByCorreoIgnoreCase("x@x.cl")).thenReturn(Optional.empty());
        assertThrows(CredencialesInvalidasException.class,
                () -> service.login(new LoginRequest("x@x.cl", "Demo1234")));
    }

    @Test
    void loginDeCuentaDesactivadaLanza403() {
        ejecutivo.setActivo(false);
        when(repository.findByCorreoIgnoreCase("eje@agencia.cl")).thenReturn(Optional.of(ejecutivo));
        assertThrows(AccesoDenegadoException.class,
                () -> service.login(new LoginRequest("eje@agencia.cl", "Demo1234")));
    }

    // ---------- Registro ----------

    @Test
    void registroCreaEjecutivoConClaveCifrada() {
        when(repository.existsByCorreoIgnoreCase("nuevo@agencia.cl")).thenReturn(false);
        Usuario u = service.registrar(new RegistroRequest(" Nuevo ", "Nuevo@Agencia.cl", "Clave1234", "Comercial", "Biobío"));

        assertEquals(Rol.EJECUTIVO, u.getRol());
        assertEquals("nuevo@agencia.cl", u.getCorreo());
        assertEquals("Nuevo", u.getNombre());
        assertTrue(encoder.matches("Clave1234", u.getClave()));
    }

    @Test
    void registroConCorreoDuplicadoLanza409() {
        when(repository.existsByCorreoIgnoreCase("admin@agencia.cl")).thenReturn(true);
        assertThrows(CorreoDuplicadoException.class, () -> service.registrar(
                new RegistroRequest("Otro", "admin@agencia.cl", "Clave1234", "Comercial", "RM")));
        verify(repository, never()).save(any());
    }

    // ---------- Recuperación ----------

    @Test
    void recuperacionGeneraCodigoDeSeisDigitos() {
        when(repository.findByCorreoIgnoreCase("eje@agencia.cl")).thenReturn(Optional.of(ejecutivo));
        String codigo = service.generarCodigoRecuperacion("eje@agencia.cl");

        assertTrue(codigo.matches("\\d{6}"));
        assertEquals(codigo, ejecutivo.getCodigoRecuperacion());
        assertTrue(ejecutivo.getCodigoExpira().isAfter(LocalDateTime.now()));
    }

    @Test
    void recuperacionDeCorreoInexistenteLanza404() {
        when(repository.findByCorreoIgnoreCase("no@existe.cl")).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> service.generarCodigoRecuperacion("no@existe.cl"));
    }

    @Test
    void restablecerConCodigoCorrectoCambiaLaClaveYBorraElCodigo() {
        ejecutivo.setCodigoRecuperacion("123456");
        ejecutivo.setCodigoExpira(LocalDateTime.now().plusMinutes(5));
        when(repository.findByCorreoIgnoreCase("eje@agencia.cl")).thenReturn(Optional.of(ejecutivo));

        service.restablecerClave(new RestablecerRequest("eje@agencia.cl", "123456", "Nueva1234"));

        assertTrue(encoder.matches("Nueva1234", ejecutivo.getClave()));
        assertNull(ejecutivo.getCodigoRecuperacion());
    }

    @Test
    void restablecerConCodigoVencidoLanza401() {
        ejecutivo.setCodigoRecuperacion("123456");
        ejecutivo.setCodigoExpira(LocalDateTime.now().minusMinutes(1));
        when(repository.findByCorreoIgnoreCase("eje@agencia.cl")).thenReturn(Optional.of(ejecutivo));

        assertThrows(CredencialesInvalidasException.class, () ->
                service.restablecerClave(new RestablecerRequest("eje@agencia.cl", "123456", "Nueva1234")));
    }

    // ---------- Perfil y clave ----------

    @Test
    void usuarioPuedeEditarSuPropioPerfil() {
        Usuario u = service.actualizarPerfil(2, 2, new PerfilRequest("Elena E.", "Comercial", "Ñuble"));
        assertEquals("Elena E.", u.getNombre());
        assertEquals("Ñuble", u.getZona());
    }

    @Test
    void ejecutivoNoPuedeEditarPerfilAjeno() {
        assertThrows(AccesoDenegadoException.class,
                () -> service.actualizarPerfil(2, 1, new PerfilRequest("Hack", "X", "Y")));
    }

    @Test
    void cambiarClaveExigeLaClaveActualCorrecta() {
        assertThrows(CredencialesInvalidasException.class,
                () -> service.cambiarClave(2, 2, new CambioClaveRequest("mala", "Nueva1234")));
        service.cambiarClave(2, 2, new CambioClaveRequest("Demo1234", "Nueva1234"));
        assertTrue(encoder.matches("Nueva1234", ejecutivo.getClave()));
    }

    // ---------- Administración ----------

    @Test
    void adminPuedeCambiarRol() {
        assertEquals(Rol.SUPERVISOR, service.cambiarRol(1, 2, Rol.SUPERVISOR).getRol());
    }

    @Test
    void ejecutivoNoPuedeCambiarRoles() {
        assertThrows(AccesoDenegadoException.class, () -> service.cambiarRol(2, 1, Rol.EJECUTIVO));
    }

    @Test
    void adminNoPuedeDesactivarseASiMismo() {
        assertThrows(AccesoDenegadoException.class, () -> service.cambiarEstado(1, 1, false));
    }

    @Test
    void adminPuedeEliminarOtroUsuario() {
        service.eliminar(1, 2);
        verify(repository).delete(ejecutivo);
    }

    @Test
    void obtenerUsuarioInexistenteLanza404() {
        when(repository.findById(99)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> service.obtener(99));
    }
}
