package cl.ipss.PracticaProfesional.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;

/**
 * Subclase de {@link Usuario} que representa el perfil de estudiante egresado.
 * Mantiene su especialidad técnica, año de egreso y la relación con sus prácticas registradas.
 */
@Entity
@Audited
@Table(name = "estudiantes")
@DiscriminatorValue("ESTUDIANTE")
@PrimaryKeyJoinColumn(name = "usuario_id")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Estudiante extends Usuario {

    @NotBlank(message = "La carrera o especialidad técnica es obligatoria")
    @Column(nullable = false, length = 100)
    private String carrera;

    @NotNull(message = "El año de egreso es obligatorio")
    @Min(value = 1990, message = "El año de egreso debe ser igual o posterior a 1990")
    @Max(value = 2100, message = "El año de egreso no puede superar 2100")
    @Column(name = "anio_egreso", nullable = false)
    private Integer anioEgreso;

    @Column(length = 200)
    private String direccion;

    @JsonIgnore
    @OneToMany(mappedBy = "estudiante", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
    private List<RegistroPractica> practicas = new ArrayList<>();
}
