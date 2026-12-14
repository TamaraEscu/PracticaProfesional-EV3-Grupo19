package cl.ipss.PracticaProfesional.model.audit;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Bitácora relacional inmutable que conserva el historial en tiempo real
 * de todas las operaciones CRUD realizadas sobre las entidades críticas,
 * incluyendo eventos de eliminación física donde el registro origen deja de existir.
 */
@Entity
@Table(
    name = "auditoria_cambios",
    indexes = {
        @Index(name = "idx_auditoria_entidad_id", columnList = "entidad, entidad_id"),
        @Index(name = "idx_auditoria_fecha", columnList = "fecha_evento")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditoriaCambio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String entidad;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;

    @Column(nullable = false, length = 30)
    private String accion;

    @Column(name = "usuario_ejecutor", nullable = false, length = 120)
    private String usuarioEjecutor;

    @Column(name = "rol_ejecutor", nullable = false, length = 40)
    private String rolEjecutor;

    @Column(name = "detalle_cambio", nullable = false, length = 1500)
    private String detalleCambio;

    @Column(name = "fecha_evento", nullable = false, updatable = false)
    private LocalDateTime fechaEvento;

    @PrePersist
    public void asignarFecha() {
        if (this.fechaEvento == null) {
            this.fechaEvento = LocalDateTime.now();
        }
    }
}
