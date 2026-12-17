package cl.duoc.usuarios.exception;

import org.springframework.http.HttpStatus;

/** 409: ya existe una cuenta con ese correo. */
public class CorreoDuplicadoException extends ApiException {

    public CorreoDuplicadoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }
}
