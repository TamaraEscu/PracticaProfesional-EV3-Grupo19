package cl.ipss.PracticaProfesional.model.audit;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Documento NoSQL almacenado en MongoDB para complementar la auditoría relacional
 * con instantáneas JSON flexibles (estado anterior/nuevo y metadatos de trazabilidad).
 */
@Document(collection = "auditoria_eventos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditoriaEventoMongo {

    @Id
    private String id;

    @Indexed
    private String entidad;

    @Indexed
    private Long entidadId;

    private String accion;

    private String usuarioEjecutor;

    private String rolEjecutor;

    private String detalleCambio;

    private Map<String, Object> estadoAnterior;

    private Map<String, Object> estadoNuevo;

    @Indexed
    private LocalDateTime fechaEvento;
}
