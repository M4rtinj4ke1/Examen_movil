package cl.duoc.usuarios.exception;

import org.springframework.http.HttpStatus;

/** 401: correo o contraseña incorrectos, o código de recuperación inválido. */
public class CredencialesInvalidasException extends ApiException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.UNAUTHORIZED;
    }
}
