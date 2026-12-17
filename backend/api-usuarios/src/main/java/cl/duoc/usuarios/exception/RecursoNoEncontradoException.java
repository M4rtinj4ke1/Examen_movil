package cl.duoc.usuarios.exception;

import org.springframework.http.HttpStatus;

/** 404: el usuario solicitado no existe. */
public class RecursoNoEncontradoException extends ApiException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.NOT_FOUND;
    }
}
