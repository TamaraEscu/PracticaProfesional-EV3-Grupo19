package cl.ipss.PracticaProfesional.exception;

/**
 * Excepción para errores de validación de reglas de negocio o datos de entrada inconsistentes (HTTP 400).
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String mensaje) {
        super(mensaje);
    }
}
