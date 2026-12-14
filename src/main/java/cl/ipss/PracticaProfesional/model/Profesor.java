package cl.ipss.PracticaProfesional.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;

/**
 * Subclase de {@link Usuario} que representa al docente supervisor de prácticas profesionales.
 */
@Entity
@Audited
@Table(name = "profesores")
@DiscriminatorValue("PROFESOR")
@PrimaryKeyJoinColumn(name = "usuario_id")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Profesor extends Usuario {

    @NotBlank(message = "El departamento académico es obligatorio")
    @Column(nullable = false, length = 100)
    private String departamento;

    @Column(length = 100)
    private String especialidad;

    @JsonIgnore
    @OneToMany(mappedBy = "profesorSupervisor", fetch = FetchType.LAZY)
    private List<RegistroPractica> practicasSupervisadas = new ArrayList<>();
}
