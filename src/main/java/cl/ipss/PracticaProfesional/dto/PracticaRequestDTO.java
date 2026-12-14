package cl.ipss.PracticaProfesional.dto;

import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDate;

/**
 * DTO de entrada para crear o actualizar un registro de práctica profesional.
 */
@Data
public class PracticaRequestDTO {

    @NotNull(message = "La fecha de inicio es obligatoria")
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de término es obligatoria")
    private LocalDate fechaTermino;

    @NotBlank(message = "La descripción de actividades es obligatoria")
    @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres")
    private String descripcionActividades;

    @Positive(message = "Las horas totales deben ser mayores a cero")
    private Integer horasTotales;

    private EstadoPractica estado;

    /**
     * Versión optimista opcional enviada por el cliente en operaciones PUT para detectar
     * modificaciones concurrentes sobre el registro de práctica.
     */
    @PositiveOrZero(message = "La versión optimista debe ser mayor o igual a cero")
    private Long version;

    /**
     * ID del estudiante dueño de la práctica.
     * Si lo envía un estudiante, debe coincidir con su propio ID o omitirse.
     * Si lo envía un profesor, es obligatorio para asignar la práctica al alumno.
     */
    private Long estudianteId;

    @NotNull(message = "El ID del profesor supervisor es obligatorio")
    @Positive(message = "El ID del profesor supervisor debe ser positivo")
    private Long profesorId;

    // --- Datos de la Empresa (empresaId existente o datos completos de nueva empresa) ---
    @Positive(message = "El ID de la empresa debe ser positivo")
    private Long empresaId;

    @Pattern(regexp = "^$|^\\d{7,8}-[\\dkK]$", message = "El RUT de la empresa debe tener formato 76543210-K")
    private String rutEmpresa;

    @Pattern(regexp = "^$|.{2,150}", message = "El nombre de la empresa debe tener entre 2 y 150 caracteres")
    private String nombreEmpresa;

    @Size(max = 200, message = "La dirección de la empresa no puede superar los 200 caracteres")
    private String direccionEmpresa;

    @Pattern(regexp = "^$|^[+]?[0-9\\s-]{8,20}$", message = "El teléfono de la empresa debe tener entre 8 y 20 dígitos")
    private String telefonoEmpresa;

    @Email(message = "El correo corporativo debe ser válido")
    private String correoEmpresa;

    @Size(max = 100, message = "El rubro no puede superar los 100 caracteres")
    private String rubroEmpresa;

    // --- Datos del Jefe Directo (jefeDirectoId existente o datos nuevos) ---
    @Positive(message = "El ID del jefe directo debe ser positivo")
    private Long jefeDirectoId;

    @Size(max = 120, message = "El nombre del jefe directo no puede superar los 120 caracteres")
    private String nombreJefeDirecto;

    @Size(max = 80, message = "El cargo del jefe directo no puede superar los 80 caracteres")
    private String cargoJefeDirecto;

    @Pattern(regexp = "^$|^[+]?[0-9\\s-]{8,20}$", message = "El teléfono del jefe directo debe tener entre 8 y 20 dígitos")
    private String telefonoJefeDirecto;

    @Email(message = "El correo del jefe directo debe ser válido")
    private String emailJefeDirecto;

    @AssertTrue(message = "La fecha de término debe ser posterior a la fecha de inicio")
    public boolean isRangoFechasValido() {
        if (fechaInicio == null || fechaTermino == null) {
            return true;
        }
        return fechaTermino.isAfter(fechaInicio);
    }
}
