package cl.ipss.PracticaProfesional.config;

import cl.ipss.PracticaProfesional.model.*;
import cl.ipss.PracticaProfesional.model.audit.AuditoriaCambio;
import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import cl.ipss.PracticaProfesional.model.enums.RolUsuario;
import cl.ipss.PracticaProfesional.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Precarga idempotente de datos iniciales para pruebas funcionales por perfil
 * (Profesor Supervisor y Estudiantes Egresados) cuando la base de datos está vacía.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final EstudianteRepository estudianteRepository;
    private final ProfesorRepository profesorRepository;
    private final EmpresaRepository empresaRepository;
    private final JefeDirectoRepository jefeDirectoRepository;
    private final RegistroPracticaRepository practicaRepository;
    private final AuditoriaCambioRepository auditoriaCambioRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            return;
        }

        // 1. Profesor Supervisor base
        Profesor profesor = new Profesor();
        profesor.setRut("12345678-9");
        profesor.setNombreCompleto("Carlos Mendoza");
        profesor.setEmail("profesor@colegio.cl");
        profesor.setPassword(passwordEncoder.encode("profesor123"));
        profesor.setTelefono("+56911112222");
        profesor.setRol(RolUsuario.ROLE_PROFESOR);
        profesor.setDepartamento("Informática y Telecomunicaciones");
        profesor.setEspecialidad("Desarrollo de Software");
        profesor = profesorRepository.save(profesor);

        // 2. Estudiantes egresados base (permite validar aislamiento entre estudiantes)
        Estudiante estudiante1 = new Estudiante();
        estudiante1.setRut("20111222-3");
        estudiante1.setNombreCompleto("Camila Soto");
        estudiante1.setEmail("estudiante@colegio.cl");
        estudiante1.setPassword(passwordEncoder.encode("estudiante123"));
        estudiante1.setTelefono("+56933334444");
        estudiante1.setRol(RolUsuario.ROLE_ESTUDIANTE);
        estudiante1.setCarrera("Técnico de Nivel Medio en Programación");
        estudiante1.setAnioEgreso(2026);
        estudiante1.setDireccion("Av. Libertador 1234, Santiago");
        estudiante1 = estudianteRepository.save(estudiante1);

        Estudiante estudiante2 = new Estudiante();
        estudiante2.setRut("20444555-6");
        estudiante2.setNombreCompleto("Diego Rojas");
        estudiante2.setEmail("diego.rojas@colegio.cl");
        estudiante2.setPassword(passwordEncoder.encode("estudiante123"));
        estudiante2.setTelefono("+56977778888");
        estudiante2.setRol(RolUsuario.ROLE_ESTUDIANTE);
        estudiante2.setCarrera("Técnico de Nivel Medio en Conectividad y Redes");
        estudiante2.setAnioEgreso(2026);
        estudiante2.setDireccion("Pasaje Los Robles 450, Maipú");
        estudiante2 = estudianteRepository.save(estudiante2);

        // 3. Empresas receptoras base
        Empresa empresa1 = empresaRepository.save(Empresa.builder()
                .rutEmpresa("76543210-K")
                .nombre("TechSur Soluciones SpA")
                .direccion("Av. Providencia 2100, Of. 402")
                .telefono("+56223334444")
                .correoContacto("contacto@techsur.cl")
                .rubro("Tecnología y Software")
                .build());

        Empresa empresa2 = empresaRepository.save(Empresa.builder()
                .rutEmpresa("76888999-2")
                .nombre("DataCloud Chile Ltda.")
                .direccion("Av. Apoquindo 4700, Piso 8")
                .telefono("+56229998888")
                .correoContacto("rrhh@datacloud.cl")
                .rubro("Infraestructura y Cloud")
                .build());

        // 4. Jefes directos asociados a cada empresa
        JefeDirecto jefe1 = jefeDirectoRepository.save(JefeDirecto.builder()
                .nombreCompleto("Andrea Valdés")
                .cargo("Jefa de Desarrollo")
                .telefono("+56955556666")
                .email("avaldes@techsur.cl")
                .empresa(empresa1)
                .build());

        JefeDirecto jefe2 = jefeDirectoRepository.save(JefeDirecto.builder()
                .nombreCompleto("Felipe Arancibia")
                .cargo("Líder de Operaciones TI")
                .telefono("+56966667777")
                .email("farancibia@datacloud.cl")
                .empresa(empresa2)
                .build());

        // 5. Prácticas iniciales semilla
        RegistroPractica practica1 = practicaRepository.save(RegistroPractica.builder()
                .fechaInicio(LocalDate.of(2026, 12, 1))
                .fechaTermino(LocalDate.of(2027, 2, 28))
                .descripcionActividades("Apoyo en desarrollo de APIs REST con Spring Boot, pruebas unitarias y documentación técnica.")
                .horasTotales(360)
                .estado(EstadoPractica.EN_CURSO)
                .estudiante(estudiante1)
                .profesorSupervisor(profesor)
                .empresa(empresa1)
                .jefeDirecto(jefe1)
                .build());

        RegistroPractica practica2 = practicaRepository.save(RegistroPractica.builder()
                .fechaInicio(LocalDate.of(2026, 12, 10))
                .fechaTermino(LocalDate.of(2027, 3, 10))
                .descripcionActividades("Soporte de redes corporativas, configuración de VLANs y monitoreo de servidores Linux.")
                .horasTotales(360)
                .estado(EstadoPractica.PENDIENTE)
                .estudiante(estudiante2)
                .profesorSupervisor(profesor)
                .empresa(empresa2)
                .jefeDirecto(jefe2)
                .build());

        auditoriaCambioRepository.save(AuditoriaCambio.builder()
                .entidad("RegistroPractica")
                .entidadId(practica1.getId())
                .accion("CREAR")
                .usuarioEjecutor("SISTEMA")
                .rolEjecutor("ROLE_SISTEMA")
                .detalleCambio("Carga inicial de práctica en TechSur Soluciones SpA para estudiante Camila Soto.")
                .build());

        auditoriaCambioRepository.save(AuditoriaCambio.builder()
                .entidad("RegistroPractica")
                .entidadId(practica2.getId())
                .accion("CREAR")
                .usuarioEjecutor("SISTEMA")
                .rolEjecutor("ROLE_SISTEMA")
                .detalleCambio("Carga inicial de práctica en DataCloud Chile Ltda. para estudiante Diego Rojas.")
                .build());

        log.info("Datos iniciales cargados correctamente (profesor, 2 estudiantes, 2 empresas, 2 practicas).");
    }
}
