package cl.ipss.PracticaProfesional.service;

import cl.ipss.PracticaProfesional.dto.CatalogoDTO;
import cl.ipss.PracticaProfesional.exception.ConflictoDatosException;
import cl.ipss.PracticaProfesional.exception.RecursoNoEncontradoException;
import cl.ipss.PracticaProfesional.model.Empresa;
import cl.ipss.PracticaProfesional.model.Estudiante;
import cl.ipss.PracticaProfesional.model.enums.RolUsuario;
import cl.ipss.PracticaProfesional.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Servicio de consulta y administración de catálogos del dominio (estudiantes, profesores,
 * empresas y jefes directos), facilitando la operación integrada del CRUD de prácticas.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogoService {

    private final EstudianteRepository estudianteRepository;
    private final ProfesorRepository profesorRepository;
    private final EmpresaRepository empresaRepository;
    private final JefeDirectoRepository jefeDirectoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RegistroPracticaRepository practicaRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoriaService;

    public List<CatalogoDTO.ProfesorResumen> listarProfesores() {
        return profesorRepository.findAll().stream()
                .map(p -> CatalogoDTO.ProfesorResumen.builder()
                        .id(p.getId())
                        .rut(p.getRut())
                        .nombreCompleto(p.getNombreCompleto())
                        .email(p.getEmail())
                        .departamento(p.getDepartamento())
                        .especialidad(p.getEspecialidad())
                        .build())
                .toList();
    }

    public List<CatalogoDTO.EmpresaResumen> listarEmpresas() {
        return empresaRepository.findAll().stream()
                .map(e -> CatalogoDTO.EmpresaResumen.builder()
                        .id(e.getId())
                        .rutEmpresa(e.getRutEmpresa())
                        .nombre(e.getNombre())
                        .direccion(e.getDireccion())
                        .telefono(e.getTelefono())
                        .rubro(e.getRubro())
                        .build())
                .toList();
    }

    public List<CatalogoDTO.JefeDirectoResumen> listarJefesPorEmpresa(Long empresaId) {
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Empresa no encontrada con ID: " + empresaId));

        return jefeDirectoRepository.findByEmpresaId(empresa.getId()).stream()
                .map(j -> CatalogoDTO.JefeDirectoResumen.builder()
                        .id(j.getId())
                        .nombreCompleto(j.getNombreCompleto())
                        .cargo(j.getCargo())
                        .telefono(j.getTelefono())
                        .email(j.getEmail())
                        .empresaId(empresa.getId())
                        .empresaNombre(empresa.getNombre())
                        .build())
                .toList();
    }

    public List<CatalogoDTO.EstudianteResumen> listarEstudiantes() {
        return estudianteRepository.findAll().stream()
                .map(this::mapEstudiante)
                .toList();
    }

    @Transactional(rollbackFor = Exception.class)
    public CatalogoDTO.EstudianteResumen registrarEstudiante(
            CatalogoDTO.NuevoEstudianteRequest request,
            String usuarioEjecutor) {

        String rutLimpio = request.getRut().trim();
        String emailLimpio = request.getEmail().trim().toLowerCase();

        if (usuarioRepository.existsByRut(rutLimpio)) {
            throw new ConflictoDatosException("Ya existe un usuario registrado con el RUT: " + rutLimpio);
        }
        if (usuarioRepository.existsByEmail(emailLimpio)) {
            throw new ConflictoDatosException("Ya existe un usuario registrado con el correo: " + emailLimpio);
        }

        Estudiante estudiante = new Estudiante();
        estudiante.setRut(rutLimpio);
        estudiante.setNombreCompleto(request.getNombreCompleto().trim());
        estudiante.setEmail(emailLimpio);
        estudiante.setPassword(passwordEncoder.encode(request.getPassword()));
        estudiante.setTelefono(request.getTelefono() != null ? request.getTelefono().trim() : null);
        estudiante.setRol(RolUsuario.ROLE_ESTUDIANTE);
        estudiante.setCarrera(request.getCarrera().trim());
        estudiante.setAnioEgreso(request.getAnioEgreso());
        estudiante.setDireccion(request.getDireccion() != null ? request.getDireccion().trim() : null);

        Estudiante guardado = estudianteRepository.saveAndFlush(estudiante);

        auditoriaService.registrarEvento(
                "Estudiante",
                guardado.getId(),
                "CREAR",
                usuarioEjecutor,
                "ROLE_PROFESOR",
                "Estudiante registrado: " + guardado.getNombreCompleto() + " (" + guardado.getRut() + ").",
                null,
                Map.of("id", guardado.getId(), "rut", guardado.getRut(), "email", guardado.getEmail()));

        return mapEstudiante(guardado);
    }

    @Transactional(rollbackFor = Exception.class)
    public void eliminarEstudiante(Long id, String usuarioEjecutor) {
        Estudiante estudiante = estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado con ID: " + id));

        if (!practicaRepository.findByEstudianteId(id).isEmpty()) {
            throw new ConflictoDatosException(
                    "No se puede eliminar al estudiante porque tiene prácticas profesionales registradas.");
        }

        Map<String, Object> snapshotAnterior = Map.of(
                "id", estudiante.getId(),
                "rut", estudiante.getRut(),
                "nombreCompleto", estudiante.getNombreCompleto(),
                "email", estudiante.getEmail());

        estudianteRepository.delete(estudiante);
        estudianteRepository.flush();

        auditoriaService.registrarEvento(
                "Estudiante",
                id,
                "ELIMINAR",
                usuarioEjecutor,
                "ROLE_PROFESOR",
                "Estudiante eliminado: " + estudiante.getNombreCompleto() + " (" + estudiante.getRut() + ").",
                snapshotAnterior,
                null);
    }

    private CatalogoDTO.EstudianteResumen mapEstudiante(Estudiante e) {
        return CatalogoDTO.EstudianteResumen.builder()
                .id(e.getId())
                .rut(e.getRut())
                .nombreCompleto(e.getNombreCompleto())
                .email(e.getEmail())
                .carrera(e.getCarrera())
                .anioEgreso(e.getAnioEgreso())
                .build();
    }
}
