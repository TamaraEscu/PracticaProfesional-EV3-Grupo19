package cl.ipss.PracticaProfesional.exception;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.TransactionSystemException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejador global de excepciones REST que garantiza respuestas JSON limpias y coherentes
 * para validaciones, integridad referencial, conflictos y control de acceso sin exponer trazas internas.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> manejarValidaciones(MethodArgumentNotValidException ex) {
        Map<String, String> erroresCampos = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            erroresCampos.put(error.getField(), error.getDefaultMessage());
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación en los datos enviados",
                "Revise los campos informados en detalles.",
                erroresCampos);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> manejarViolacionRestricciones(ConstraintViolationException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            errores.put(violation.getPropertyPath().toString(), violation.getMessage());
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación de entidad",
                "Los datos ingresados incumplen las restricciones del dominio.",
                errores);
    }

    @ExceptionHandler({BadRequestException.class, IllegalArgumentException.class})
    public ResponseEntity<Map<String, Object>> manejarBadRequest(RuntimeException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Solicitud inválida",
                ex.getMessage(),
                null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> manejarJsonInvalido(HttpMessageNotReadableException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Formato JSON o tipo de dato inválido",
                "Verifique la sintaxis JSON, el formato de fechas (YYYY-MM-DD) y los valores permitidos.",
                null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> manejarParametroInvalido(MethodArgumentTypeMismatchException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Parámetro inválido",
                "El parámetro '" + ex.getName() + "' no tiene un formato válido.",
                null);
    }

    @ExceptionHandler(TransactionSystemException.class)
    public ResponseEntity<Map<String, Object>> manejarErrorTransaccion(TransactionSystemException ex) {
        Throwable causa = ex;
        while (causa != null) {
            if (causa instanceof ConstraintViolationException cve) {
                return manejarViolacionRestricciones(cve);
            }
            causa = causa.getCause();
        }
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Error de validación en la transacción",
                "Los datos enviados incumplen las reglas de integridad del dominio.",
                null);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> manejarParametroFaltante(MissingServletRequestParameterException ex) {
        return construirRespuesta(
                HttpStatus.BAD_REQUEST,
                "Parámetro obligatorio faltante",
                "Debe proporcionar el parámetro '" + ex.getParameterName() + "'.",
                null);
    }

    @ExceptionHandler({RecursoNoEncontradoException.class, EntityNotFoundException.class})
    public ResponseEntity<Map<String, Object>> manejarNoEncontrado(RuntimeException ex) {
        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Recurso no encontrado",
                ex.getMessage(),
                null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> manejarRutaInexistente(NoResourceFoundException ex) {
        return construirRespuesta(
                HttpStatus.NOT_FOUND,
                "Recurso no encontrado",
                "La ruta solicitada no existe en la API.",
                null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> manejarMetodoNoSoportado(HttpRequestMethodNotSupportedException ex) {
        return construirRespuesta(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Método HTTP no permitido",
                "El método '" + ex.getMethod() + "' no está soportado para este endpoint.",
                null);
    }

    @ExceptionHandler({OperacionNoPermitidaException.class, AccessDeniedException.class})
    public ResponseEntity<Map<String, Object>> manejarAccesoDenegado(RuntimeException ex) {
        return construirRespuesta(
                HttpStatus.FORBIDDEN,
                "Operación no permitida",
                ex.getMessage(),
                null);
    }

    @ExceptionHandler({
        ConflictoDatosException.class,
        DataIntegrityViolationException.class,
        ObjectOptimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, Object>> manejarConflicto(Exception ex) {
        String mensaje = ex instanceof ConflictoDatosException
                ? ex.getMessage()
                : "Conflicto de integridad o concurrencia: el registro ya existe o fue modificado simultáneamente.";
        return construirRespuesta(
                HttpStatus.CONFLICT,
                "Conflicto de integridad de datos",
                mensaje,
                null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> manejarErrorInesperado(Exception ex) {
        return construirRespuesta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                "No fue posible procesar la solicitud. Contacte al administrador.",
                null);
    }

    private ResponseEntity<Map<String, Object>> construirRespuesta(
            HttpStatus status,
            String error,
            String mensaje,
            Map<String, String> detalles) {

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("timestamp", LocalDateTime.now());
        respuesta.put("estado", status.value());
        respuesta.put("error", error);
        respuesta.put("mensaje", mensaje);
        if (detalles != null && !detalles.isEmpty()) {
            respuesta.put("detalles", detalles);
        }
        return ResponseEntity.status(status).body(respuesta);
    }
}
