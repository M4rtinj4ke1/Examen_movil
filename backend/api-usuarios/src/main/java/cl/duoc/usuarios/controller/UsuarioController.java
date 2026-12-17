package cl.duoc.usuarios.controller;

import cl.duoc.usuarios.dto.Dtos.CambioClaveRequest;
import cl.duoc.usuarios.dto.Dtos.CambioEstadoRequest;
import cl.duoc.usuarios.dto.Dtos.CambioRolRequest;
import cl.duoc.usuarios.dto.Dtos.MensajeResponse;
import cl.duoc.usuarios.dto.Dtos.PerfilRequest;
import cl.duoc.usuarios.dto.Dtos.UsuarioResponse;
import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CRUD de usuarios. Las operaciones que modifican datos reciben el encabezado
 * X-Usuario-Id (quién hace la petición) y el servicio valida sus permisos según el rol.
 */
@RestController
@RequestMapping("/api/usuarios")
@CrossOrigin(origins = "*")
public class UsuarioController {

    static final String HEADER_USUARIO = "X-Usuario-Id";

    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /** GET /api/usuarios?rol=EJECUTIVO → lista (el filtro por rol es opcional). */
    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar(@RequestParam(required = false) Rol rol) {
        return ResponseEntity.ok(service.listar(rol).stream().map(UsuarioResponse::desde).toList());
    }

    /** GET /api/usuarios/{id} → 200 o 404. */
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtener(@PathVariable Integer id) {
        return ResponseEntity.ok(UsuarioResponse.desde(service.obtener(id)));
    }

    /** PUT /api/usuarios/{id} → modifica el perfil (el propio usuario o un administrador). */
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(@RequestHeader(HEADER_USUARIO) Integer solicitanteId,
                                                            @PathVariable Integer id,
                                                            @Valid @RequestBody PerfilRequest req) {
        return ResponseEntity.ok(UsuarioResponse.desde(service.actualizarPerfil(solicitanteId, id, req)));
    }

    /** PUT /api/usuarios/{id}/clave → cambia la contraseña (solo el propio usuario). */
    @PutMapping("/{id}/clave")
    public ResponseEntity<MensajeResponse> cambiarClave(@RequestHeader(HEADER_USUARIO) Integer solicitanteId,
                                                        @PathVariable Integer id,
                                                        @Valid @RequestBody CambioClaveRequest req) {
        service.cambiarClave(solicitanteId, id, req);
        return ResponseEntity.ok(new MensajeResponse("Contraseña actualizada"));
    }

    /** PUT /api/usuarios/{id}/rol → solo ADMINISTRADOR. */
    @PutMapping("/{id}/rol")
    public ResponseEntity<UsuarioResponse> cambiarRol(@RequestHeader(HEADER_USUARIO) Integer solicitanteId,
                                                      @PathVariable Integer id,
                                                      @Valid @RequestBody CambioRolRequest req) {
        return ResponseEntity.ok(UsuarioResponse.desde(service.cambiarRol(solicitanteId, id, req.rol())));
    }

    /** PUT /api/usuarios/{id}/estado → activa o desactiva una cuenta (solo ADMINISTRADOR). */
    @PutMapping("/{id}/estado")
    public ResponseEntity<UsuarioResponse> cambiarEstado(@RequestHeader(HEADER_USUARIO) Integer solicitanteId,
                                                         @PathVariable Integer id,
                                                         @Valid @RequestBody CambioEstadoRequest req) {
        return ResponseEntity.ok(UsuarioResponse.desde(service.cambiarEstado(solicitanteId, id, req.activo())));
    }

    /** DELETE /api/usuarios/{id} → 204 (solo ADMINISTRADOR). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@RequestHeader(HEADER_USUARIO) Integer solicitanteId,
                                         @PathVariable Integer id) {
        service.eliminar(solicitanteId, id);
        return ResponseEntity.noContent().build();
    }
}
