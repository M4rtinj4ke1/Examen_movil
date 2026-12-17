package cl.duoc.usuarios.exception;

import org.springframework.http.HttpStatus;

/**
 * Excepción base de la API. Cada subclase define su propio código HTTP,
 * así el GlobalExceptionHandler responde a todas con un solo método (polimorfismo).
 */
public abstract class ApiException extends RuntimeException {

    protected ApiException(String mensaje) {
        super(mensaje);
    }

    public abstract HttpStatus getStatus();
}
