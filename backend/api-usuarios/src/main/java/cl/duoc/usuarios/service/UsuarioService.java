package cl.duoc.usuarios.service;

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Lógica de negocio de usuarios: autenticación, registro, recuperación
 * de contraseña, perfil y administración de roles.
 * Las reglas que fallan lanzan excepciones específicas (subclases de ApiException).
 */
@Service
public class UsuarioService {

    static final int MINUTOS_VALIDEZ_CODIGO = 15;

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();

    public UsuarioService(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    // ---------- Autenticación ----------

    @Transactional(readOnly = true)
    public Usuario login(LoginRequest req) {
        Usuario u = repository.findByCorreoIgnoreCase(req.correo().trim())
                .orElseThrow(() -> new CredencialesInvalidasException("Correo o contraseña incorrectos"));
        // Mismo mensaje si el correo no existe o si la clave es incorrecta: no revela qué correos están registrados
        if (!encoder.matches(req.clave(), u.getClave())) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }
        if (!Boolean.TRUE.equals(u.getActivo())) {
            throw new AccesoDenegadoException("Tu cuenta está desactivada. Contacta al administrador");
        }
        return u;
    }

    /** Registro público: toda cuenta nueva parte como EJECUTIVO; solo un administrador cambia el rol. */
    @Transactional
    public Usuario registrar(RegistroRequest req) {
        String correo = req.correo().trim().toLowerCase();
        if (repository.existsByCorreoIgnoreCase(correo)) {
            throw new CorreoDuplicadoException("Ya existe una cuenta con ese correo");
        }
        Usuario nuevo = Usuario.builder()
                .nombre(req.nombre().trim())
                .correo(correo)
                .clave(encoder.encode(req.clave()))
                .rol(Rol.EJECUTIVO)
                .area(req.area().trim())
                .zona(req.zona().trim())
                .activo(true)
                .build();
        return repository.save(nuevo);
    }

    // ---------- Recuperación de contraseña ----------

    /** Genera un código de 6 dígitos válido por 15 minutos y lo devuelve (simula el envío por correo). */
    @Transactional
    public String generarCodigoRecuperacion(String correo) {
        Usuario u = buscarPorCorreo(correo);
        String codigo = String.format("%06d", random.nextInt(1_000_000));
        u.setCodigoRecuperacion(codigo);
        u.setCodigoExpira(LocalDateTime.now().plusMinutes(MINUTOS_VALIDEZ_CODIGO));
        repository.save(u);
        return codigo;
    }

    @Transactional
    public void restablecerClave(RestablecerRequest req) {
        Usuario u = buscarPorCorreo(req.correo());
        boolean codigoValido = req.codigo().equals(u.getCodigoRecuperacion())
                && u.getCodigoExpira() != null
                && u.getCodigoExpira().isAfter(LocalDateTime.now());
        if (!codigoValido) {
            throw new CredencialesInvalidasException("El código es incorrecto o ya venció");
        }
        u.setClave(encoder.encode(req.nuevaClave()));
        // El código se usa una sola vez
        u.setCodigoRecuperacion(null);
        u.setCodigoExpira(null);
        repository.save(u);
    }

    // ---------- Consultas ----------

    @Transactional(readOnly = true)
    public List<Usuario> listar(Rol rol) {
        return rol == null ? repository.findAllByOrderByNombreAsc() : repository.findByRolOrderByNombreAsc(rol);
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con id " + id));
    }

    // ---------- Perfil (lo modifica el propio usuario o un administrador) ----------

    @Transactional
    public Usuario actualizarPerfil(Integer solicitanteId, Integer id, PerfilRequest req) {
        verificarPropioOAdmin(solicitanteId, id);
        Usuario u = obtener(id);
        u.setNombre(req.nombre().trim());
        u.setArea(req.area().trim());
        u.setZona(req.zona().trim());
        return repository.save(u);
    }

    /** Cambio de contraseña: solo el propio usuario y confirmando la contraseña actual. */
    @Transactional
    public void cambiarClave(Integer solicitanteId, Integer id, CambioClaveRequest req) {
        if (!id.equals(solicitanteId)) {
            throw new AccesoDenegadoException("Solo puedes cambiar tu propia contraseña");
        }
        Usuario u = obtener(id);
        if (!encoder.matches(req.claveActual(), u.getClave())) {
            throw new CredencialesInvalidasException("La contraseña actual no es correcta");
        }
        u.setClave(encoder.encode(req.claveNueva()));
        repository.save(u);
    }

    // ---------- Administración (solo ADMINISTRADOR) ----------

    @Transactional
    public Usuario cambiarRol(Integer solicitanteId, Integer id, Rol rol) {
        verificarAdmin(solicitanteId);
        if (id.equals(solicitanteId)) {
            throw new AccesoDenegadoException("No puedes cambiar tu propio rol");
        }
        Usuario u = obtener(id);
        u.setRol(rol);
        return repository.save(u);
    }

    @Transactional
    public Usuario cambiarEstado(Integer solicitanteId, Integer id, boolean activo) {
        verificarAdmin(solicitanteId);
        if (id.equals(solicitanteId)) {
            throw new AccesoDenegadoException("No puedes desactivar tu propia cuenta");
        }
        Usuario u = obtener(id);
        u.setActivo(activo);
        return repository.save(u);
    }

    @Transactional
    public void eliminar(Integer solicitanteId, Integer id) {
        verificarAdmin(solicitanteId);
        if (id.equals(solicitanteId)) {
            throw new AccesoDenegadoException("No puedes eliminar tu propia cuenta");
        }
        repository.delete(obtener(id));
    }

    // ---------- Reglas de acceso ----------

    void verificarAdmin(Integer solicitanteId) {
        Usuario solicitante = solicitanteActivo(solicitanteId);
        if (solicitante.getRol() != Rol.ADMINISTRADOR) {
            throw new AccesoDenegadoException("Solo un administrador puede realizar esta acción");
        }
    }

    void verificarPropioOAdmin(Integer solicitanteId, Integer id) {
        Usuario solicitante = solicitanteActivo(solicitanteId);
        if (!solicitante.getId().equals(id) && solicitante.getRol() != Rol.ADMINISTRADOR) {
            throw new AccesoDenegadoException("No puedes modificar el perfil de otro usuario");
        }
    }

    private Usuario solicitanteActivo(Integer solicitanteId) {
        Usuario s = repository.findById(solicitanteId)
                .orElseThrow(() -> new AccesoDenegadoException("Usuario solicitante no válido"));
        if (!Boolean.TRUE.equals(s.getActivo())) {
            throw new AccesoDenegadoException("Tu cuenta está desactivada");
        }
        return s;
    }

    private Usuario buscarPorCorreo(String correo) {
        return repository.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una cuenta con ese correo"));
    }
}
