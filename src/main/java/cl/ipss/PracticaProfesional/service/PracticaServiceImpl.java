package cl.ipss.PracticaProfesional.service;

import cl.ipss.PracticaProfesional.dto.CambioEstadoRequestDTO;
import cl.ipss.PracticaProfesional.dto.PracticaRequestDTO;
import cl.ipss.PracticaProfesional.dto.PracticaResponseDTO;
import cl.ipss.PracticaProfesional.exception.BadRequestException;
import cl.ipss.PracticaProfesional.exception.ConflictoDatosException;
import cl.ipss.PracticaProfesional.exception.OperacionNoPermitidaException;
import cl.ipss.PracticaProfesional.exception.RecursoNoEncontradoException;
import cl.ipss.PracticaProfesional.model.*;
import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import cl.ipss.PracticaProfesional.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Implementación de las reglas de negocio y gestión transaccional ({@link Transactional})
 * para las operaciones CRUD de prácticas profesionales según rol de usuario.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PracticaServiceImpl implements PracticaService {

    private final RegistroPracticaRepository practicaRepository;
    private final EstudianteRepository estudianteRepository;
    private final ProfesorRepository profesorRepository;
    private final EmpresaRepository empresaRepository;
    private final JefeDirectoRepository jefeDirectoRepository;
    private final AuditoriaService auditoriaService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticaResponseDTO crearPractica(
            PracticaRequestDTO request,
            String emailUsuarioAutenticado,
            boolean esProfesor) {

        validarRangoFechas(request.getFechaInicio(), request.getFechaTermino());

        Estudiante estudiante = resolverEstudianteParaCreacion(request, emailUsuarioAutenticado, esProfesor);
        Profesor profesor = buscarProfesor(request.getProfesorId());
        Empresa empresa = resolverEmpresa(request);
        JefeDirecto jefeDirecto = resolverJefeDirecto(request, empresa);

        RegistroPractica practica = RegistroPractica.builder()
                .fechaInicio(request.getFechaInicio())
                .fechaTermino(request.getFechaTermino())
                .descripcionActividades(request.getDescripcionActividades().trim())
                .horasTotales(request.getHorasTotales())
                .estado(esProfesor && request.getEstado() != null ? request.getEstado() : EstadoPractica.PENDIENTE)
                .estudiante(estudiante)
                .profesorSupervisor(profesor)
                .empresa(empresa)
                .jefeDirecto(jefeDirecto)
                .build();

        RegistroPractica guardada = practicaRepository.saveAndFlush(practica);

        auditoriaService.registrarEvento(
                "RegistroPractica",
                guardada.getId(),
                "CREAR",
                emailUsuarioAutenticado,
                esProfesor ? "ROLE_PROFESOR" : "ROLE_ESTUDIANTE",
                String.format("Práctica creada para estudiante '%s' en empresa '%s' (estado: %s).",
                        estudiante.getNombreCompleto(), empresa.getNombre(), guardada.getEstado()),
                null,
                capturarSnapshot(guardada));

        return mapToResponseDTO(guardada);
    }

    @Override
    public List<PracticaResponseDTO> listarPracticasPorPerfil(
            String emailUsuarioAutenticado,
            boolean esProfesor,
            EstadoPractica estado,
            Long estudianteId) {

        List<RegistroPractica> practicas;
        if (esProfesor) {
            practicas = practicaRepository.findAllConDetalles();
            if (estudianteId != null) {
                practicas = practicas.stream()
                        .filter(p -> p.getEstudiante().getId().equals(estudianteId))
                        .toList();
            }
        } else {
            if (estudianteId != null) {
                Estudiante autenticado = estudianteRepository.findByEmail(emailUsuarioAutenticado)
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "No se encontró perfil de estudiante para: " + emailUsuarioAutenticado));
                if (!autenticado.getId().equals(estudianteId)) {
                    throw new OperacionNoPermitidaException(
                            "No tiene permisos para consultar prácticas de otro estudiante.");
                }
            }
            practicas = practicaRepository.findByEstudianteEmail(emailUsuarioAutenticado);
        }

        if (estado != null) {
            practicas = practicas.stream()
                    .filter(p -> p.getEstado() == estado)
                    .toList();
        }

        return practicas.stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    @Override
    public PracticaResponseDTO obtenerPracticaPorId(
            Long id,
            String emailUsuarioAutenticado,
            boolean esProfesor) {

        RegistroPractica practica = buscarPracticaConDetalles(id);

        if (!esProfesor && !practica.getEstudiante().getEmail().equalsIgnoreCase(emailUsuarioAutenticado)) {
            throw new OperacionNoPermitidaException(
                    "No tiene permisos para consultar los detalles de una práctica de otro estudiante.");
        }

        return mapToResponseDTO(practica);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticaResponseDTO actualizarPractica(
            Long id,
            PracticaRequestDTO request,
            String emailUsuarioAutenticado) {

        validarRangoFechas(request.getFechaInicio(), request.getFechaTermino());

        RegistroPractica practica = buscarPracticaConDetalles(id);
        if (practica.getEstado() == EstadoPractica.FINALIZADA) {
            throw new BadRequestException("No se puede modificar una práctica que ya se encuentra FINALIZADA.");
        }
        if (request.getVersion() != null && !request.getVersion().equals(practica.getVersion())) {
            throw new ConflictoDatosException(
                    "Conflicto de concurrencia optimista: la práctica fue modificada previamente (versión actual: "
                            + practica.getVersion() + ").");
        }
        Map<String, Object> snapshotAnterior = capturarSnapshot(practica);
        EstadoPractica estadoAnterior = practica.getEstado();

        practica.setFechaInicio(request.getFechaInicio());
        practica.setFechaTermino(request.getFechaTermino());
        practica.setDescripcionActividades(request.getDescripcionActividades().trim());
        practica.setHorasTotales(request.getHorasTotales());

        if (request.getEstado() != null) {
            practica.setEstado(request.getEstado());
        }

        if (request.getEstudianteId() != null
                && !request.getEstudianteId().equals(practica.getEstudiante().getId())) {
            Estudiante nuevoEstudiante = estudianteRepository.findById(request.getEstudianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Estudiante no encontrado con ID: " + request.getEstudianteId()));
            practica.setEstudiante(nuevoEstudiante);
        }

        if (request.getProfesorId() != null
                && !request.getProfesorId().equals(practica.getProfesorSupervisor().getId())) {
            practica.setProfesorSupervisor(buscarProfesor(request.getProfesorId()));
        }

        Empresa empresa = resolverEmpresa(request);
        JefeDirecto jefeDirecto = resolverJefeDirecto(request, empresa);
        practica.setEmpresa(empresa);
        practica.setJefeDirecto(jefeDirecto);

        RegistroPractica actualizada = practicaRepository.saveAndFlush(practica);

        auditoriaService.registrarEvento(
                "RegistroPractica",
                actualizada.getId(),
                "ACTUALIZAR",
                emailUsuarioAutenticado,
                "ROLE_PROFESOR",
                String.format("Práctica #%d actualizada. Estado: %s -> %s. Empresa: '%s'.",
                        actualizada.getId(), estadoAnterior, actualizada.getEstado(), empresa.getNombre()),
                snapshotAnterior,
                capturarSnapshot(actualizada));

        return mapToResponseDTO(actualizada);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticaResponseDTO cambiarEstadoPractica(
            Long id,
            CambioEstadoRequestDTO request,
            String emailUsuarioAutenticado) {

        RegistroPractica practica = buscarPracticaConDetalles(id);
        Map<String, Object> snapshotAnterior = capturarSnapshot(practica);
        EstadoPractica estadoAnterior = practica.getEstado();

        if (estadoAnterior == EstadoPractica.FINALIZADA) {
            throw new BadRequestException(
                    "No se permite cambiar el estado de una práctica que ya se encuentra FINALIZADA.");
        }
        if (estadoAnterior == request.getEstado()) {
            throw new BadRequestException(
                    "La práctica ya se encuentra en estado " + estadoAnterior + ".");
        }

        practica.setEstado(request.getEstado());
        RegistroPractica actualizada = practicaRepository.saveAndFlush(practica);

        String obs = (request.getObservacion() != null && !request.getObservacion().isBlank())
                ? " Observación: " + request.getObservacion().trim()
                : "";

        auditoriaService.registrarEvento(
                "RegistroPractica",
                actualizada.getId(),
                "CAMBIAR_ESTADO",
                emailUsuarioAutenticado,
                "ROLE_PROFESOR",
                String.format("Cambio de estado en práctica #%d: %s -> %s.%s",
                        actualizada.getId(), estadoAnterior, actualizada.getEstado(), obs),
                snapshotAnterior,
                capturarSnapshot(actualizada));

        return mapToResponseDTO(actualizada);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void eliminarPractica(Long id, String emailUsuarioAutenticado) {
        RegistroPractica practica = buscarPracticaConDetalles(id);
        Map<String, Object> snapshotAnterior = capturarSnapshot(practica);

        String detalle = String.format(
                "Práctica #%d eliminada (estudiante '%s', empresa '%s', estado previo: %s).",
                practica.getId(),
                practica.getEstudiante().getNombreCompleto(),
                practica.getEmpresa().getNombre(),
                practica.getEstado());

        practicaRepository.delete(practica);
        practicaRepository.flush();

        auditoriaService.registrarEvento(
                "RegistroPractica",
                id,
                "ELIMINAR",
                emailUsuarioAutenticado,
                "ROLE_PROFESOR",
                detalle,
                snapshotAnterior,
                null);
    }

    private RegistroPractica buscarPracticaConDetalles(Long id) {
        return practicaRepository.findByIdConDetalles(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Práctica profesional no encontrada con ID: " + id));
    }

    private Estudiante resolverEstudianteParaCreacion(
            PracticaRequestDTO request,
            String emailUsuarioAutenticado,
            boolean esProfesor) {

        if (esProfesor) {
            if (request.getEstudianteId() == null) {
                throw new BadRequestException("El profesor debe indicar el ID del estudiante (estudianteId).");
            }
            return estudianteRepository.findById(request.getEstudianteId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Estudiante no encontrado con ID: " + request.getEstudianteId()));
        }

        Estudiante autenticado = estudianteRepository.findByEmail(emailUsuarioAutenticado)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró perfil de estudiante para: " + emailUsuarioAutenticado));

        if (request.getEstudianteId() != null && !autenticado.getId().equals(request.getEstudianteId())) {
            throw new OperacionNoPermitidaException(
                    "Un estudiante solo puede registrar prácticas asociadas a su propio perfil.");
        }
        return autenticado;
    }

    private Profesor buscarProfesor(Long profesorId) {
        return profesorRepository.findById(profesorId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Profesor supervisor no encontrado con ID: " + profesorId));
    }

    private void validarRangoFechas(LocalDate fechaInicio, LocalDate fechaTermino) {
        if (!fechaTermino.isAfter(fechaInicio)) {
            throw new BadRequestException("La fecha de término debe ser posterior a la fecha de inicio.");
        }
    }

    private Empresa resolverEmpresa(PracticaRequestDTO request) {
        if (request.getEmpresaId() != null) {
            return empresaRepository.findById(request.getEmpresaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Empresa no encontrada con ID: " + request.getEmpresaId()));
        }

        String rutLimpio = request.getRutEmpresa() != null ? request.getRutEmpresa().trim() : "";
        if (rutLimpio.isEmpty()) {
            throw new BadRequestException(
                    "Debe indicar 'empresaId' existente o 'rutEmpresa' con los datos completos de la empresa.");
        }

        return empresaRepository.findByRutEmpresa(rutLimpio)
                .orElseGet(() -> {
                    validarCamposEmpresaNueva(request);
                    Empresa nuevaEmpresa = Empresa.builder()
                            .rutEmpresa(rutLimpio)
                            .nombre(request.getNombreEmpresa().trim())
                            .direccion(request.getDireccionEmpresa().trim())
                            .telefono(request.getTelefonoEmpresa().trim())
                            .correoContacto(esTextoValido(request.getCorreoEmpresa())
                                    ? request.getCorreoEmpresa().trim()
                                    : null)
                            .rubro(esTextoValido(request.getRubroEmpresa())
                                    ? request.getRubroEmpresa().trim()
                                    : null)
                            .build();
                    return empresaRepository.save(nuevaEmpresa);
                });
    }

    private JefeDirecto resolverJefeDirecto(PracticaRequestDTO request, Empresa empresa) {
        if (request.getJefeDirectoId() != null) {
            JefeDirecto jefeExistente = jefeDirectoRepository.findById(request.getJefeDirectoId())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "Jefe directo no encontrado con ID: " + request.getJefeDirectoId()));
            if (!jefeExistente.getEmpresa().getId().equals(empresa.getId())) {
                throw new BadRequestException(
                        "El jefe directo seleccionado no pertenece a la empresa '" + empresa.getNombre() + "'.");
            }
            return jefeExistente;
        }

        validarCamposJefeNuevo(request);
        String emailJefe = request.getEmailJefeDirecto().trim();

        return jefeDirectoRepository.findByEmailAndEmpresaId(emailJefe, empresa.getId())
                .orElseGet(() -> {
                    JefeDirecto nuevoJefe = JefeDirecto.builder()
                            .nombreCompleto(request.getNombreJefeDirecto().trim())
                            .cargo(request.getCargoJefeDirecto().trim())
                            .telefono(request.getTelefonoJefeDirecto().trim())
                            .email(emailJefe)
                            .empresa(empresa)
                            .build();
                    return jefeDirectoRepository.save(nuevoJefe);
                });
    }

    private void validarCamposEmpresaNueva(PracticaRequestDTO request) {
        if (!esTextoValido(request.getNombreEmpresa())
                || !esTextoValido(request.getDireccionEmpresa())
                || !esTextoValido(request.getTelefonoEmpresa())) {
            throw new BadRequestException(
                    "Para registrar una nueva empresa debe informar nombreEmpresa, direccionEmpresa y telefonoEmpresa.");
        }
        if (request.getNombreEmpresa().trim().length() < 2) {
            throw new BadRequestException("El nombre de la empresa debe tener al menos 2 caracteres.");
        }
    }

    private void validarCamposJefeNuevo(PracticaRequestDTO request) {
        if (!esTextoValido(request.getNombreJefeDirecto())
                || !esTextoValido(request.getCargoJefeDirecto())
                || !esTextoValido(request.getTelefonoJefeDirecto())
                || !esTextoValido(request.getEmailJefeDirecto())) {
            throw new BadRequestException(
                    "Para registrar un nuevo jefe directo debe informar nombreJefeDirecto, cargoJefeDirecto, telefonoJefeDirecto y emailJefeDirecto.");
        }
    }

    private boolean esTextoValido(String valor) {
        return valor != null && !valor.isBlank();
    }

    private Map<String, Object> capturarSnapshot(RegistroPractica p) {
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("id", p.getId());
        snap.put("version", p.getVersion());
        snap.put("estado", p.getEstado() != null ? p.getEstado().name() : null);
        snap.put("fechaInicio", p.getFechaInicio() != null ? p.getFechaInicio().toString() : null);
        snap.put("fechaTermino", p.getFechaTermino() != null ? p.getFechaTermino().toString() : null);
        snap.put("horasTotales", p.getHorasTotales());
        snap.put("estudianteId", p.getEstudiante().getId());
        snap.put("profesorId", p.getProfesorSupervisor().getId());
        snap.put("empresaId", p.getEmpresa().getId());
        snap.put("jefeDirectoId", p.getJefeDirecto().getId());
        return snap;
    }

    private PracticaResponseDTO mapToResponseDTO(RegistroPractica p) {
        return PracticaResponseDTO.builder()
                .id(p.getId())
                .version(p.getVersion())
                .fechaInicio(p.getFechaInicio())
                .fechaTermino(p.getFechaTermino())
                .descripcionActividades(p.getDescripcionActividades())
                .horasTotales(p.getHorasTotales())
                .estado(p.getEstado())
                .estudianteId(p.getEstudiante().getId())
                .estudianteNombre(p.getEstudiante().getNombreCompleto())
                .estudianteRut(p.getEstudiante().getRut())
                .estudianteCarrera(p.getEstudiante().getCarrera())
                .profesorId(p.getProfesorSupervisor().getId())
                .profesorNombre(p.getProfesorSupervisor().getNombreCompleto())
                .profesorDepartamento(p.getProfesorSupervisor().getDepartamento())
                .empresaId(p.getEmpresa().getId())
                .empresaRut(p.getEmpresa().getRutEmpresa())
                .empresaNombre(p.getEmpresa().getNombre())
                .empresaDireccion(p.getEmpresa().getDireccion())
                .empresaTelefono(p.getEmpresa().getTelefono())
                .jefeDirectoId(p.getJefeDirecto().getId())
                .jefeDirectoNombre(p.getJefeDirecto().getNombreCompleto())
                .jefeDirectoCargo(p.getJefeDirecto().getCargo())
                .jefeDirectoTelefono(p.getJefeDirecto().getTelefono())
                .jefeDirectoEmail(p.getJefeDirecto().getEmail())
                .fechaCreacion(p.getFechaCreacion())
                .creadoPor(p.getCreadoPor())
                .fechaModificacion(p.getFechaModificacion())
                .modificadoPor(p.getModificadoPor())
                .build();
    }
}
