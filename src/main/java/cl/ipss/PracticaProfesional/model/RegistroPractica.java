package cl.ipss.PracticaProfesional.model;

import cl.ipss.PracticaProfesional.model.audit.Auditable;
import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.envers.Audited;

import java.time.LocalDate;

/**
 * Entidad central que consolida la práctica profesional de un estudiante, vinculando
 * de forma obligatoria al estudiante, profesor supervisor, empresa y jefe directo.
 * Incluye control de concurrencia optimista ({@link Version}) y trazabilidad histórica vía Envers.
 */
@Entity
@Audited
@Table(name = "registros_practicas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistroPractica extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @NotNull(message = "La fecha de inicio es obligatoria")
    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @NotNull(message = "La fecha de término es obligatoria")
    @Column(name = "fecha_termino", nullable = false)
    private LocalDate fechaTermino;

    @NotBlank(message = "La descripción de actividades es obligatoria")
    @Size(min = 10, max = 1000, message = "La descripción debe tener entre 10 y 1000 caracteres")
    @Column(name = "descripcion_actividades", nullable = false, length = 1000)
    private String descripcionActividades;

    @Positive(message = "Las horas totales deben ser mayores a 0")
    @Column(name = "horas_totales")
    private Integer horasTotales;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoPractica estado = EstadoPractica.PENDIENTE;

    @NotNull(message = "El estudiante es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "estudiante_id", nullable = false)
    private Estudiante estudiante;

    @NotNull(message = "El profesor supervisor es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profesor_id", nullable = false)
    private Profesor profesorSupervisor;

    @NotNull(message = "La empresa es obligatoria")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @NotNull(message = "El jefe directo es obligatorio")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jefe_directo_id", nullable = false)
    private JefeDirecto jefeDirecto;

    @AssertTrue(message = "La fecha de término debe ser posterior a la fecha de inicio")
    public boolean isRangoFechasValido() {
        if (fechaInicio == null || fechaTermino == null) {
            return true;
        }
        return fechaTermino.isAfter(fechaInicio);
    }
}
