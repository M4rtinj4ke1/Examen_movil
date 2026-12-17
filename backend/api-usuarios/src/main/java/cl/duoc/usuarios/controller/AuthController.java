package cl.duoc.usuarios.controller;

import cl.duoc.usuarios.dto.Dtos.LoginRequest;
import cl.duoc.usuarios.dto.Dtos.MensajeResponse;
import cl.duoc.usuarios.dto.Dtos.RecuperarRequest;
import cl.duoc.usuarios.dto.Dtos.RecuperarResponse;
import cl.duoc.usuarios.dto.Dtos.RegistroRequest;
import cl.duoc.usuarios.dto.Dtos.RestablecerRequest;
import cl.duoc.usuarios.dto.Dtos.UsuarioResponse;
import cl.duoc.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos (no requieren sesión): login, registro y recuperación de contraseña.
 */
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UsuarioService service;

    public AuthController(UsuarioService service) {
        this.service = service;
    }

    /** POST /api/auth/login → 200 con el usuario, 401 si las credenciales no coinciden, 403 si está desactivado. */
    @PostMapping("/login")
    public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(UsuarioResponse.desde(service.login(req)));
    }

    /** POST /api/auth/registro → 201 con el usuario creado (rol EJECUTIVO), 409 si el correo ya existe. */
    @PostMapping("/registro")
    public ResponseEntity<UsuarioResponse> registro(@Valid @RequestBody RegistroRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioResponse.desde(service.registrar(req)));
    }

    /** POST /api/auth/recuperar → 200 con el código (simula el correo), 404 si el correo no existe. */
    @PostMapping("/recuperar")
    public ResponseEntity<RecuperarResponse> recuperar(@Valid @RequestBody RecuperarRequest req) {
        String codigo = service.generarCodigoRecuperacion(req.correo());
        return ResponseEntity.ok(new RecuperarResponse(
                "Código de recuperación generado. Es válido por 15 minutos.", codigo));
    }

    /** POST /api/auth/restablecer → 200 si el código es correcto, 401 si es incorrecto o venció. */
    @PostMapping("/restablecer")
    public ResponseEntity<MensajeResponse> restablecer(@Valid @RequestBody RestablecerRequest req) {
        service.restablecerClave(req);
        return ResponseEntity.ok(new MensajeResponse("Contraseña actualizada. Ya puedes iniciar sesión"));
    }
}
