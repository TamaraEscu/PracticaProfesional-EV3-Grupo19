package cl.ipss.PracticaProfesional.repository;

import cl.ipss.PracticaProfesional.model.audit.AuditoriaCambio;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositorio JPA para consultar la bitácora relacional de auditoría de cambios.
 */
@Repository
public interface AuditoriaCambioRepository extends JpaRepository<AuditoriaCambio, Long> {

    List<AuditoriaCambio> findAllByOrderByFechaEventoDesc();

    List<AuditoriaCambio> findByEntidadAndEntidadIdOrderByFechaEventoDesc(String entidad, Long entidadId);
}
