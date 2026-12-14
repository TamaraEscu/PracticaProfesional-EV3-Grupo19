package cl.ipss.PracticaProfesional.model;

import cl.ipss.PracticaProfesional.model.audit.Auditable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;

/**
 * Representa al supervisor o jefe directo asignado al estudiante dentro de la empresa receptora.
 */
@Entity
@Audited
@Table(name = "jefes_directos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JefeDirecto extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El nombre del jefe directo es obligatorio")
    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @NotBlank(message = "El cargo del jefe directo es obligatorio")
    @Column(nullable = false, length = 80)
    private String cargo;

    @NotBlank(message = "El teléfono del jefe directo es obligatorio")
    @Pattern(regexp = "^[+]?[0-9\\s-]{8,20}$", message = "El teléfono del jefe directo debe tener entre 8 y 20 dígitos válidos")
    @Column(nullable = false, length = 20)
    private String telefono;

    @NotBlank(message = "El correo del jefe directo es obligatorio")
    @Email(message = "Formato de correo electrónico inválido")
    @Column(nullable = false, length = 100)
    private String email;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @JsonIgnore
    @OneToMany(mappedBy = "jefeDirecto", fetch = FetchType.LAZY)
    @Builder.Default
    private List<RegistroPractica> practicas = new ArrayList<>();
}
