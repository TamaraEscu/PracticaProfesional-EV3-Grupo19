package cl.ipss.PracticaProfesional.dto;

import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * DTO para actualizar exclusivamente el estado de seguimiento de una práctica profesional.
 */
@Data
public class CambioEstadoRequestDTO {

    @NotNull(message = "El nuevo estado de la práctica es obligatorio")
    private EstadoPractica estado;

    @Size(max = 300, message = "La observación no puede superar los 300 caracteres")
    private String observacion;
}
