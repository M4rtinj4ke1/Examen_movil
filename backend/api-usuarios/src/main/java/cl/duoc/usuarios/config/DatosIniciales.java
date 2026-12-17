package cl.duoc.usuarios.config;

import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.model.Usuario;
import cl.duoc.usuarios.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea un usuario ficticio por cada rol la primera vez que se levanta el servicio
 * (solo si la tabla está vacía). Todos los datos son ficticios, como exige el caso.
 * Contraseña de todos: Demo1234
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;

    public DatosIniciales(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) return;

        String clave = encoder.encode("Demo1234");
        repository.save(crear("Ana Administradora", "admin@agencia.cl", clave, Rol.ADMINISTRADOR, "Administración", "Región Metropolitana"));
        repository.save(crear("Sergio Supervisor", "supervisor@agencia.cl", clave, Rol.SUPERVISOR, "Comercial", "Región Metropolitana"));
        repository.save(crear("Elena Ejecutiva", "ejecutivo@agencia.cl", clave, Rol.EJECUTIVO, "Comercial", "Valparaíso"));
        repository.save(crear("Mario Marketing", "marketing@agencia.cl", clave, Rol.MARKETING, "Marketing", "Región Metropolitana"));
    }

    private Usuario crear(String nombre, String correo, String clave, Rol rol, String area, String zona) {
        return Usuario.builder()
                .nombre(nombre).correo(correo).clave(clave).rol(rol)
                .area(area).zona(zona).activo(true)
                .build();
    }
}
