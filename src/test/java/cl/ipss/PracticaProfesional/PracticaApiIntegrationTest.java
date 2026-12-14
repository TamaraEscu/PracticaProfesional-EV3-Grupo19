package cl.ipss.PracticaProfesional;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PracticaApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static Long practicaCreadaPorEstudianteId;
    private static Long practicaCreadaPorProfesorId;

    @Test
    @Order(1)
    void sinCredencialesDebeResponder401JsonLimpio() throws Exception {
        mockMvc.perform(get("/api/practicas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.estado").value(401))
                .andExpect(jsonPath("$.error").value("No autenticado"));
    }

    @Test
    @Order(2)
    void estudianteListaSoloSusPracticasYNoPuedeLeerNiFiltrarDeOtroEstudiante() throws Exception {
        // Camila solo ve su práctica semilla (estado EN_CURSO), no la de Diego
        mockMvc.perform(get("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].estudianteNombre").value("Camila Soto"));

        // Intentar leer la práctica #2 (de Diego Rojas) o filtrar por otro estudianteId devuelve 403 Forbidden
        mockMvc.perform(get("/api/practicas/2")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));

        mockMvc.perform(get("/api/practicas?estudianteId=3")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));

        // Intentar crear práctica a nombre de otro estudiante -> 403 Forbidden
        String payloadAjeno = """
                {
                  "fechaInicio": "2027-01-05",
                  "fechaTermino": "2027-03-30",
                  "descripcionActividades": "Intento de crear práctica asignada a otro estudiante.",
                  "horasTotales": 360,
                  "estudianteId": 3,
                  "profesorId": 1,
                  "empresaId": 1,
                  "jefeDirectoId": 1
                }
                """;
        mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadAjeno))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.estado").value(403));

        // Puede consultar catálogos de profesores, empresas y jefes directos, pero no estudiantes ni auditoría
        mockMvc.perform(get("/api/catalogos/profesores")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/catalogos/empresas/1/jefes-directos")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].empresaNombre").value("TechSur Soluciones SpA"));

        mockMvc.perform(get("/api/catalogos/estudiantes")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auditoria")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(3)
    void estudianteCreaPracticaPropiaYTieneBloqueadoPutPatchYDelete() throws Exception {
        String payload = """
                {
                  "fechaInicio": "2027-01-05",
                  "fechaTermino": "2027-03-30",
                  "descripcionActividades": "Desarrollo de módulo de reportería con Spring Data JPA y pruebas automatizadas.",
                  "horasTotales": 360,
                  "profesorId": 1,
                  "empresaId": 1,
                  "jefeDirectoId": 1
                }
                """;

        MvcResult res = mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andExpect(jsonPath("$.estudianteNombre").value("Camila Soto"))
                .andExpect(jsonPath("$.creadoPor").value("estudiante@colegio.cl"))
                .andExpect(jsonPath("$.fechaCreacion").isNotEmpty())
                .andReturn();

        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        practicaCreadaPorEstudianteId = json.get("id").asLong();

        // Estudiante no puede actualizar, cambiar estado ni eliminar prácticas
        mockMvc.perform(put("/api/practicas/" + practicaCreadaPorEstudianteId)
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/practicas/" + practicaCreadaPorEstudianteId + "/estado")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_CURSO\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/practicas/" + practicaCreadaPorEstudianteId)
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123")))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(4)
    void profesorGestionaCicloCompletoConVersionOptimistaYAuditoriaPostEliminacion() throws Exception {
        String crearPayload = """
                {
                  "fechaInicio": "2027-02-01",
                  "fechaTermino": "2027-04-30",
                  "descripcionActividades": "Integración de servicios REST, control de calidad QA y migración SQL.",
                  "horasTotales": 400,
                  "estado": "EN_CURSO",
                  "estudianteId": 3,
                  "profesorId": 1,
                  "rutEmpresa": "77123456-7",
                  "nombreEmpresa": "AndesSoft Ingeniería S.A.",
                  "direccionEmpresa": "Av. Las Condes 9500, Santiago",
                  "telefonoEmpresa": "+56224445555",
                  "correoEmpresa": "talento@andessoft.cl",
                  "rubroEmpresa": "Consultoría TI",
                  "nombreJefeDirecto": "Marcela Fuentes",
                  "cargoJefeDirecto": "Arquitecta de Software",
                  "telefonoJefeDirecto": "+56988887777",
                  "emailJefeDirecto": "mfuentes@andessoft.cl"
                }
                """;

        MvcResult res = mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(crearPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("EN_CURSO"))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.estudianteNombre").value("Diego Rojas"))
                .andExpect(jsonPath("$.empresaNombre").value("AndesSoft Ingeniería S.A."))
                .andExpect(jsonPath("$.jefeDirectoNombre").value("Marcela Fuentes"))
                .andExpect(jsonPath("$.creadoPor").value("profesor@colegio.cl"))
                .andReturn();

        practicaCreadaPorProfesorId = objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();

        // Filtrado por estado y estudianteId exclusivo del profesor
        mockMvc.perform(get("/api/practicas?estado=EN_CURSO&estudianteId=3")
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(practicaCreadaPorProfesorId));

        // Actualizar con PUT enviando versión actual (0 -> 1) y verificar timestamps de modificación
        String putPayload = """
                {
                  "version": 0,
                  "fechaInicio": "2027-02-01",
                  "fechaTermino": "2027-05-15",
                  "descripcionActividades": "Actualización: desarrollo backend Java 21, pruebas MockMvc y auditoría Envers.",
                  "horasTotales": 450,
                  "estado": "EN_CURSO",
                  "estudianteId": 3,
                  "profesorId": 1,
                  "rutEmpresa": "77123456-7",
                  "nombreJefeDirecto": "Marcela Fuentes",
                  "cargoJefeDirecto": "Arquitecta de Software",
                  "telefonoJefeDirecto": "+56988887777",
                  "emailJefeDirecto": "mfuentes@andessoft.cl"
                }
                """;

        mockMvc.perform(put("/api/practicas/" + practicaCreadaPorProfesorId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.horasTotales").value(450))
                .andExpect(jsonPath("$.modificadoPor").value("profesor@colegio.cl"))
                .andExpect(jsonPath("$.fechaModificacion").isNotEmpty());

        // Reenviar PUT con versión obsoleta (version=0 cuando la actual es 1) -> 409 Conflict
        mockMvc.perform(put("/api/practicas/" + practicaCreadaPorProfesorId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));

        // Cambiar estado con PATCH a FINALIZADA
        mockMvc.perform(patch("/api/practicas/" + practicaCreadaPorProfesorId + "/estado")
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"FINALIZADA\",\"observacion\":\"Evaluación final aprobada con 7.0\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("FINALIZADA"))
                .andExpect(jsonPath("$.version").value(2));

        // Regla de negocio: no permite cambiar estado ni modificar una práctica ya FINALIZADA -> 400 Bad Request
        mockMvc.perform(patch("/api/practicas/" + practicaCreadaPorProfesorId + "/estado")
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"EN_CURSO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        mockMvc.perform(put("/api/practicas/" + practicaCreadaPorProfesorId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(putPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // Eliminar práctica y verificar conservación íntegra de bitácora SQL + revisiones Envers
        mockMvc.perform(delete("/api/practicas/" + practicaCreadaPorProfesorId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/practicas/" + practicaCreadaPorProfesorId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/auditoria/practicas/" + practicaCreadaPorProfesorId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].accion", hasItems("CREAR", "ACTUALIZAR", "CAMBIAR_ESTADO", "ELIMINAR")));

        mockMvc.perform(get("/api/auditoria/practicas/" + practicaCreadaPorProfesorId + "/revisiones")
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipoRevision", hasItems("ADD", "MOD", "DEL")));
    }

    @Test
    @Order(5)
    void validacionesIntegridadYConflictosRespondenSinErrores500() throws Exception {
        // Fechas invertidas -> 400 Bad Request
        String fechasMal = """
                {
                  "fechaInicio": "2027-05-10",
                  "fechaTermino": "2027-04-01",
                  "descripcionActividades": "Descripción suficientemente larga para pasar tamaño.",
                  "horasTotales": 300,
                  "profesorId": 1,
                  "empresaId": 1,
                  "jefeDirectoId": 1
                }
                """;
        mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fechasMal))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // Empresa nueva incompleta -> 400 Bad Request
        String empresaIncompleta = """
                {
                  "fechaInicio": "2027-05-01",
                  "fechaTermino": "2027-07-01",
                  "descripcionActividades": "Descripción suficientemente larga para validar empresa nueva.",
                  "horasTotales": 320,
                  "profesorId": 1,
                  "rutEmpresa": "77999000-1",
                  "jefeDirectoId": 1
                }
                """;
        mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaIncompleta))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // Empresa nueva con nombre de 1 carácter -> 400 Bad Request (sin fuga a 500)
        String empresaNombreCorto = """
                {
                  "fechaInicio": "2027-05-01",
                  "fechaTermino": "2027-07-01",
                  "descripcionActividades": "Descripción suficientemente larga para validar nombre corto.",
                  "horasTotales": 320,
                  "profesorId": 1,
                  "rutEmpresa": "77999001-K",
                  "nombreEmpresa": "A",
                  "direccionEmpresa": "Av. Prueba 123",
                  "telefonoEmpresa": "+56221112222",
                  "nombreJefeDirecto": "Pedro Lagos",
                  "cargoJefeDirecto": "Jefe TI",
                  "telefonoJefeDirecto": "+56912345678",
                  "emailJefeDirecto": "plagos@empresa.cl"
                }
                """;
        mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(empresaNombreCorto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // Jefe directo de empresa distinta -> 400 Bad Request
        String jefeDeOtraEmpresa = """
                {
                  "fechaInicio": "2027-05-01",
                  "fechaTermino": "2027-07-01",
                  "descripcionActividades": "Descripción suficientemente larga para validar jefe cruzado.",
                  "horasTotales": 320,
                  "profesorId": 1,
                  "empresaId": 1,
                  "jefeDirectoId": 2
                }
                """;
        mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jefeDeOtraEmpresa))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // JSON malformado -> 400 Bad Request
        mockMvc.perform(post("/api/practicas")
                        .with(httpBasic("estudiante@colegio.cl", "estudiante123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fechaInicio\": \"fecha-invalida\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));

        // Registrar estudiante con RUT duplicado -> 409 Conflict
        String estudianteDuplicado = """
                {
                  "rut": "20111222-3",
                  "nombreCompleto": "Estudiante Duplicado",
                  "email": "nuevo.unico@colegio.cl",
                  "password": "claveSegura123",
                  "telefono": "+56912345678",
                  "carrera": "Técnico en Programación",
                  "anioEgreso": 2026
                }
                """;
        mockMvc.perform(post("/api/catalogos/estudiantes")
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estudianteDuplicado))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));
    }

    @Test
    @Order(6)
    void deleteEstudianteValidaIntegridadReferencial409YPermiteEliminarSinPracticas() throws Exception {
        // Camila Soto (ID 2) tiene prácticas activas -> 409 Conflict
        mockMvc.perform(delete("/api/catalogos/estudiantes/2")
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.estado").value(409));

        // Crear alumno temporal sin prácticas y eliminarlo limpiamente -> 204 + auditoría
        String nuevoEstudiante = """
                {
                  "rut": "20999888-7",
                  "nombreCompleto": "Sebastián Paredes",
                  "email": "sebastian.paredes@colegio.cl",
                  "password": "estudiante123",
                  "telefono": "+56999990000",
                  "carrera": "Técnico de Nivel Medio en Programación",
                  "anioEgreso": 2026,
                  "direccion": "Av. Matta 420, Santiago"
                }
                """;
        MvcResult creado = mockMvc.perform(post("/api/catalogos/estudiantes")
                        .with(httpBasic("profesor@colegio.cl", "profesor123"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(nuevoEstudiante))
                .andExpect(status().isCreated())
                .andReturn();

        Long nuevoId = objectMapper.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/catalogos/estudiantes/" + nuevoId)
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auditoria")
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].entidad", hasItem("Estudiante")))
                .andExpect(jsonPath("$[*].accion", hasItem("ELIMINAR")));
    }

    @Test
    @Order(7)
    void rutasYMetodosInvalidosDevuelven404Y405SinErrores500() throws Exception {
        mockMvc.perform(get("/api/ruta-inexistente")
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.estado").value(404));

        mockMvc.perform(delete("/api/catalogos/profesores")
                        .with(httpBasic("profesor@colegio.cl", "profesor123")))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.estado").value(405));
    }
}
