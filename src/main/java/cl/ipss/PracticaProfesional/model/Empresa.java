package cl.ipss.PracticaProfesional.model;

import cl.ipss.PracticaProfesional.model.audit.Auditable;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.hibernate.envers.Audited;

import java.util.ArrayList;
import java.util.List;

/**
 * Representa la empresa colaboradora donde el estudiante ejecuta su práctica profesional.
 * Garantiza unicidad por {@code rutEmpresa} para evitar duplicidad de organizaciones.
 */
@Entity
@Audited
@Table(name = "empresas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Empresa extends Auditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El RUT de la empresa es obligatorio")
    @Pattern(regexp = "^\\d{7,8}-[\\dkK]$", message = "El RUT de empresa debe tener formato 76543210-K")
    @Column(name = "rut_empresa", nullable = false, unique = true, length = 12)
    private String rutEmpresa;

    @NotBlank(message = "El nombre de la empresa es obligatorio")
    @Size(min = 2, max = 150, message = "El nombre de empresa debe tener entre 2 y 150 caracteres")
    @Column(nullable = false, length = 150)
    private String nombre;

    @NotBlank(message = "La dirección de la empresa es obligatoria")
    @Column(nullable = false, length = 200)
    private String direccion;

    @NotBlank(message = "El teléfono de la empresa es obligatorio")
    @Pattern(regexp = "^[+]?[0-9\\s-]{8,20}$", message = "El teléfono de empresa debe tener entre 8 y 20 dígitos válidos")
    @Column(nullable = false, length = 20)
    private String telefono;

    @Email(message = "El correo corporativo debe ser válido")
    @Column(name = "correo_contacto", length = 100)
    private String correoContacto;

    @Column(length = 100)
    private String rubro;

    @JsonIgnore
    @OneToMany(mappedBy = "empresa", cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.LAZY)
    @Builder.Default
    private List<JefeDirecto> jefesDirectos = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "empresa", fetch = FetchType.LAZY)
    @Builder.Default
    private List<RegistroPractica> practicas = new ArrayList<>();
}
