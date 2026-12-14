package cl.ipss.PracticaProfesional.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

/**
 * DTOs resumidos y de registro para los catálogos de apoyo (estudiantes, profesores, empresas y jefes).
 */
public final class CatalogoDTO {

    private CatalogoDTO() {
    }

    @Data
    @Builder
    public static class EstudianteResumen {
        private Long id;
        private String rut;
        private String nombreCompleto;
        private String email;
        private String carrera;
        private Integer anioEgreso;
    }

    @Data
    @Builder
    public static class ProfesorResumen {
        private Long id;
        private String rut;
        private String nombreCompleto;
        private String email;
        private String departamento;
        private String especialidad;
    }

    @Data
    @Builder
    public static class EmpresaResumen {
        private Long id;
        private String rutEmpresa;
        private String nombre;
        private String direccion;
        private String telefono;
        private String rubro;
    }

    @Data
    @Builder
    public static class JefeDirectoResumen {
        private Long id;
        private String nombreCompleto;
        private String cargo;
        private String telefono;
        private String email;
        private Long empresaId;
        private String empresaNombre;
    }

    @Data
    public static class NuevoEstudianteRequest {
        @NotBlank(message = "El RUT es obligatorio")
        @Pattern(regexp = "^\\d{7,8}-[\\dkK]$", message = "El RUT debe tener formato 12345678-9")
        private String rut;

        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(min = 3, max = 120)
        private String nombreCompleto;

        @NotBlank(message = "El correo electrónico es obligatorio")
        @Email(message = "El formato del correo electrónico no es válido")
        private String email;

        @NotBlank(message = "La contraseña inicial es obligatoria")
        @Size(min = 6, max = 60, message = "La contraseña debe tener al menos 6 caracteres")
        private String password;

        @Pattern(regexp = "^$|^[+]?[0-9\\s-]{8,20}$", message = "Teléfono inválido")
        private String telefono;

        @NotBlank(message = "La carrera es obligatoria")
        @Size(max = 100, message = "La carrera no puede superar los 100 caracteres")
        private String carrera;

        @NotNull(message = "El año de egreso es obligatorio")
        @Min(1990)
        @Max(2100)
        private Integer anioEgreso;

        @Size(max = 200, message = "La dirección no puede superar los 200 caracteres")
        private String direccion;
    }
}
