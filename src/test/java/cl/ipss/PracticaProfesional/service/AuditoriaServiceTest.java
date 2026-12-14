package cl.ipss.PracticaProfesional.service;

import cl.ipss.PracticaProfesional.model.audit.AuditoriaCambio;
import cl.ipss.PracticaProfesional.model.audit.AuditoriaEventoMongo;
import cl.ipss.PracticaProfesional.repository.AuditoriaCambioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private AuditoriaCambioRepository auditoriaCambioRepository;

    @Mock
    private ObjectProvider<MongoTemplate> mongoTemplateProvider;

    @Mock
    private MongoTemplate mongoTemplate;

    private AuditoriaService auditoriaService;

    @BeforeEach
    void setUp() {
        auditoriaService = new AuditoriaService(auditoriaCambioRepository, mongoTemplateProvider);
        ReflectionTestUtils.setField(auditoriaService, "mongoAuditEnabled", true);
    }

    @Test
    void debeRegistrarAuditoriaEnSqlYReplicarEnMongoCuandoEstaActivo() {
        when(mongoTemplateProvider.getIfAvailable()).thenReturn(mongoTemplate);

        auditoriaService.registrarEvento(
                "RegistroPractica",
                10L,
                "ACTUALIZAR",
                "profesor@colegio.cl",
                "ROLE_PROFESOR",
                "Cambio de estado PENDIENTE -> EN_CURSO",
                Map.of("estado", "PENDIENTE"),
                Map.of("estado", "EN_CURSO"));

        ArgumentCaptor<AuditoriaCambio> sqlCaptor = ArgumentCaptor.forClass(AuditoriaCambio.class);
        verify(auditoriaCambioRepository).save(sqlCaptor.capture());
        assertEquals("RegistroPractica", sqlCaptor.getValue().getEntidad());
        assertEquals(10L, sqlCaptor.getValue().getEntidadId());
        assertEquals("ACTUALIZAR", sqlCaptor.getValue().getAccion());

        ArgumentCaptor<AuditoriaEventoMongo> mongoCaptor = ArgumentCaptor.forClass(AuditoriaEventoMongo.class);
        verify(mongoTemplate).save(mongoCaptor.capture());
        assertEquals("PENDIENTE", mongoCaptor.getValue().getEstadoAnterior().get("estado"));
        assertEquals("EN_CURSO", mongoCaptor.getValue().getEstadoNuevo().get("estado"));
    }

    @Test
    void debeConservarRegistroSqlSiMongoFalla() {
        when(mongoTemplateProvider.getIfAvailable()).thenReturn(mongoTemplate);
        doThrow(new RuntimeException("Mongo connection refused"))
                .when(mongoTemplate).save(any(AuditoriaEventoMongo.class));

        assertDoesNotThrow(() -> auditoriaService.registrarEvento(
                "RegistroPractica",
                11L,
                "CREAR",
                "estudiante@colegio.cl",
                "ROLE_ESTUDIANTE",
                "Registro inicial",
                null,
                Map.of("estado", "PENDIENTE")));

        verify(auditoriaCambioRepository).save(any(AuditoriaCambio.class));
    }
}
