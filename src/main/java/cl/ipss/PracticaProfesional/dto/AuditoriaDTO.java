package cl.ipss.PracticaProfesional.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTOs livianos para exponer eventos de auditoría y revisiones Envers en tiempo real.
 */
public final class AuditoriaDTO {

    private AuditoriaDTO() {
    }

    @Data
    @Builder
    public static class CambioHistorial {
        private Long id;
        private String entidad;
        private Long entidadId;
        private String accion;
        private String usuarioEjecutor;
        private String rolEjecutor;
        private String detalleCambio;
        private LocalDateTime fechaEvento;
    }

    @Data
    @Builder
    public static class RevisionEnvers {
        private Number revisionNumero;
        private String tipoRevision;
        private LocalDateTime fechaRevision;
        private Long practicaId;
        private String estado;
        private LocalDate fechaInicio;
        private LocalDate fechaTermino;
        private Integer horasTotales;
        private String modificadoPor;
    }
}
