package cl.duoc.usuarios.dto;

import cl.duoc.usuarios.model.Rol;
import cl.duoc.usuarios.model.Usuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

/**
 * DTOs (objetos de transferencia): lo que entra y sale por la API.
 * Son records de Java (inmutables) y llevan las validaciones de Bean Validation,
 * que se activan con @Valid en el controlador.
 */
public final class Dtos {

    private Dtos() {
    }

    // Regla de contraseña: mínimo 8 caracteres, al menos una mayúscula y un número
    public static final String REGEX_CLAVE = "^(?=.*[A-Z])(?=.*\\d).{8,}$";
    public static final String MENSAJE_CLAVE = "Mínimo 8 caracteres, con una mayúscula y un número";

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido")
            String correo,
            @NotBlank(message = "La contraseña es obligatoria")
            String clave) {
    }

    public record RegistroRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
            String nombre,
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido")
            String correo,
            @NotBlank(message = "La contraseña es obligatoria")
            @Pattern(regexp = REGEX_CLAVE, message = MENSAJE_CLAVE)
            String clave,
            @NotBlank(message = "El área es obligatoria")
            String area,
            @NotBlank(message = "La zona es obligatoria")
            String zona) {
    }

    public record RecuperarRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido")
            String correo) {
    }

    public record RestablecerRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no es válido")
            String correo,
            @NotBlank(message = "El código es obligatorio")
            @Pattern(regexp = "^\\d{6}$", message = "El código tiene 6 dígitos")
            String codigo,
            @NotBlank(message = "La contraseña es obligatoria")
            @Pattern(regexp = REGEX_CLAVE, message = MENSAJE_CLAVE)
            String nuevaClave) {
    }

    public record PerfilRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(min = 3, max = 80, message = "El nombre debe tener entre 3 y 80 caracteres")
            String nombre,
            @NotBlank(message = "El área es obligatoria")
            String area,
            @NotBlank(message = "La zona es obligatoria")
            String zona) {
    }

    public record CambioClaveRequest(
            @NotBlank(message = "La contraseña actual es obligatoria")
            String claveActual,
            @NotBlank(message = "La contraseña nueva es obligatoria")
            @Pattern(regexp = REGEX_CLAVE, message = MENSAJE_CLAVE)
            String claveNueva) {
    }

    public record CambioRolRequest(
            @NotNull(message = "El rol es obligatorio")
            Rol rol) {
    }

    public record CambioEstadoRequest(
            @NotNull(message = "El estado es obligatorio")
            Boolean activo) {
    }

    /** Respuesta pública de un usuario: no incluye la contraseña ni el código de recuperación. */
    public record UsuarioResponse(
            Integer id,
            String nombre,
            String correo,
            Rol rol,
            String area,
            String zona,
            Boolean activo) {

        public static UsuarioResponse desde(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getCorreo(), u.getRol(),
                    u.getArea(), u.getZona(), u.getActivo());
        }
    }

    /**
     * Respuesta de recuperación. Como el caso prohíbe enviar correos reales,
     * el código se devuelve en "codigoDemo" para simular el correo (aviso interno).
     */
    public record RecuperarResponse(String mensaje, String codigoDemo) {
    }

    public record MensajeResponse(String mensaje) {
    }

    /** Formato único de error: la app lo lee para mostrar el mensaje en cada campo. */
    public record ErrorResponse(int status, String mensaje, Map<String, String> errores) {
    }
}
