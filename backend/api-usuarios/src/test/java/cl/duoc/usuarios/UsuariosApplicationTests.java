package cl.duoc.usuarios;

import cl.duoc.usuarios.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class UsuariosApplicationTests {

	@Autowired
	private UsuarioRepository repository;

	@Test
	void contextoCargaYCreaUnUsuarioPorRol() {
		// DatosIniciales crea los 4 usuarios de prueba al iniciar
		assertEquals(4, repository.count());
	}
}
