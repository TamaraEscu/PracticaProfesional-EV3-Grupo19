package cl.ipss.PracticaProfesional.dto;

import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO de salida con el detalle consolidado de la práctica, sus relaciones y metadatos de auditoría.
 */
@Data
@Builder
public class PracticaResponseDTO {
    private Long id;
    private Long version;
    private LocalDate fechaInicio;
    private LocalDate fechaTermino;
    private String descripcionActividades;
    private Integer horasTotales;
    private EstadoPractica estado;

    // Datos Estudiante
    private Long estudianteId;
    private String estudianteNombre;
    private String estudianteRut;
    private String estudianteCarrera;

    // Datos Profesor Supervisor
    private Long profesorId;
    private String profesorNombre;
    private String profesorDepartamento;

    // Datos Empresa
    private Long empresaId;
    private String empresaRut;
    private String empresaNombre;
    private String empresaDireccion;
    private String empresaTelefono;

    // Datos Jefe Directo
    private Long jefeDirectoId;
    private String jefeDirectoNombre;
    private String jefeDirectoCargo;
    private String jefeDirectoTelefono;
    private String jefeDirectoEmail;

    // Datos de Auditoría (Criterio 1.4)
    private LocalDateTime fechaCreacion;
    private String creadoPor;
    private LocalDateTime fechaModificacion;
    private String modificadoPor;
}
