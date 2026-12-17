package cl.duoc.usuarios.exception;

import org.springframework.http.HttpStatus;

/** 403: el usuario no tiene permiso para esta acción (o su cuenta está desactivada). */
public class AccesoDenegadoException extends ApiException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.FORBIDDEN;
    }
}
