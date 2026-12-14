package cl.ipss.PracticaProfesional.exception;

/**
 * Excepción para conflictos de integridad, duplicados o concurrencia optimista (HTTP 409).
 */
public class ConflictoDatosException extends RuntimeException {
    public ConflictoDatosException(String mensaje) {
        super(mensaje);
    }
}
