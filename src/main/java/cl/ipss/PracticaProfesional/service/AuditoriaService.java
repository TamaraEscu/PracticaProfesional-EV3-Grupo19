package cl.ipss.PracticaProfesional.service;

import cl.ipss.PracticaProfesional.dto.AuditoriaDTO;
import cl.ipss.PracticaProfesional.model.RegistroPractica;
import cl.ipss.PracticaProfesional.model.audit.AuditoriaCambio;
import cl.ipss.PracticaProfesional.model.audit.AuditoriaEventoMongo;
import cl.ipss.PracticaProfesional.repository.AuditoriaCambioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionMapping;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/**
 * Servicio encargado del rastreo de auditoría en tiempo real mediante tres mecanismos complementarios:
 * 1) Bitácora relacional inmutable ({@link AuditoriaCambio}),
 * 2) Versionado histórico de entidades con Hibernate Envers ({@code *_AUD}), y
 * 3) Replicación documental NoSQL en MongoDB cuando la instancia está habilitada.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditoriaService {

    private final AuditoriaCambioRepository auditoriaCambioRepository;
    private final ObjectProvider<MongoTemplate> mongoTemplateProvider;

    @PersistenceContext
    private EntityManager entityManager;

    @Value("${app.auditoria.mongodb.enabled:true}")
    private boolean mongoAuditEnabled;

    @Transactional
    public void registrarEvento(
            String entidad,
            Long entidadId,
            String accion,
            String usuarioEjecutor,
            String rolEjecutor,
            String detalleCambio,
            Map<String, Object> estadoAnterior,
            Map<String, Object> estadoNuevo) {

        LocalDateTime ahora = LocalDateTime.now();

        AuditoriaCambio registroSql = AuditoriaCambio.builder()
                .entidad(entidad)
                .entidadId(entidadId)
                .accion(accion)
                .usuarioEjecutor(usuarioEjecutor)
                .rolEjecutor(rolEjecutor)
                .detalleCambio(detalleCambio)
                .fechaEvento(ahora)
                .build();
        auditoriaCambioRepository.save(registroSql);

        if (mongoAuditEnabled) {
            registrarEnMongoSeguro(entidad, entidadId, accion, usuarioEjecutor, rolEjecutor,
                    detalleCambio, estadoAnterior, estadoNuevo, ahora);
        }
    }

    public List<AuditoriaDTO.CambioHistorial> listarHistorialGeneral() {
        return auditoriaCambioRepository.findAllByOrderByFechaEventoDesc().stream()
                .map(this::mapCambio)
                .toList();
    }

    public List<AuditoriaDTO.CambioHistorial> listarHistorialPorPractica(Long practicaId) {
        return auditoriaCambioRepository
                .findByEntidadAndEntidadIdOrderByFechaEventoDesc("RegistroPractica", practicaId)
                .stream()
                .map(this::mapCambio)
                .toList();
    }

    @SuppressWarnings("unchecked")
    public List<AuditoriaDTO.RevisionEnvers> listarRevisionesPractica(Long practicaId) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Object[]> filas = auditReader.createQuery()
                .forRevisionsOfEntity(RegistroPractica.class, false, true)
                .add(AuditEntity.id().eq(practicaId))
                .addOrder(AuditEntity.revisionNumber().desc())
                .getResultList();

        return filas.stream().map(fila -> {
            RegistroPractica snapshot = (RegistroPractica) fila[0];
            RevisionMapping revEntity = (RevisionMapping) fila[1];
            RevisionType tipo = (RevisionType) fila[2];

            return AuditoriaDTO.RevisionEnvers.builder()
                    .revisionNumero(revEntity.getId())
                    .tipoRevision(tipo.name())
                    .fechaRevision(LocalDateTime.ofInstant(
                            revEntity.getRevisionDate().toInstant(),
                            ZoneId.systemDefault()))
                    .practicaId(snapshot.getId())
                    .estado(snapshot.getEstado() != null ? snapshot.getEstado().name() : null)
                    .fechaInicio(snapshot.getFechaInicio())
                    .fechaTermino(snapshot.getFechaTermino())
                    .horasTotales(snapshot.getHorasTotales())
                    .modificadoPor(snapshot.getModificadoPor() != null
                            ? snapshot.getModificadoPor()
                            : snapshot.getCreadoPor())
                    .build();
        }).toList();
    }

    private void registrarEnMongoSeguro(
            String entidad,
            Long entidadId,
            String accion,
            String usuarioEjecutor,
            String rolEjecutor,
            String detalleCambio,
            Map<String, Object> estadoAnterior,
            Map<String, Object> estadoNuevo,
            LocalDateTime ahora) {

        MongoTemplate mongoTemplate = mongoTemplateProvider.getIfAvailable();
        if (mongoTemplate == null) {
            return;
        }
        try {
            AuditoriaEventoMongo documento = AuditoriaEventoMongo.builder()
                    .entidad(entidad)
                    .entidadId(entidadId)
                    .accion(accion)
                    .usuarioEjecutor(usuarioEjecutor)
                    .rolEjecutor(rolEjecutor)
                    .detalleCambio(detalleCambio)
                    .estadoAnterior(estadoAnterior)
                    .estadoNuevo(estadoNuevo)
                    .fechaEvento(ahora)
                    .build();
            mongoTemplate.save(documento);
        } catch (RuntimeException ex) {
            // Degrada sin abortar la transacción MySQL/JPA si el demonio MongoDB no está disponible
            log.warn("No se pudo replicar el evento de auditoría {}#{} en MongoDB (conservado en SQL): {}",
                    entidad, entidadId, ex.getMessage());
        }
    }

    private AuditoriaDTO.CambioHistorial mapCambio(AuditoriaCambio cambio) {
        return AuditoriaDTO.CambioHistorial.builder()
                .id(cambio.getId())
                .entidad(cambio.getEntidad())
                .entidadId(cambio.getEntidadId())
                .accion(cambio.getAccion())
                .usuarioEjecutor(cambio.getUsuarioEjecutor())
                .rolEjecutor(cambio.getRolEjecutor())
                .detalleCambio(cambio.getDetalleCambio())
                .fechaEvento(cambio.getFechaEvento())
                .build();
    }
}
