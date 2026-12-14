package cl.ipss.PracticaProfesional.service;

import cl.ipss.PracticaProfesional.dto.CambioEstadoRequestDTO;
import cl.ipss.PracticaProfesional.dto.PracticaRequestDTO;
import cl.ipss.PracticaProfesional.dto.PracticaResponseDTO;
import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;

import java.util.List;

/**
 * Contrato de servicios de negocio para la gestión de prácticas profesionales
 * según perfil de acceso (Estudiante y Profesor).
 */
public interface PracticaService {

    PracticaResponseDTO crearPractica(
            PracticaRequestDTO request,
            String emailUsuarioAutenticado,
            boolean esProfesor);

    List<PracticaResponseDTO> listarPracticasPorPerfil(
            String emailUsuarioAutenticado,
            boolean esProfesor,
            EstadoPractica estado,
            Long estudianteId);

    PracticaResponseDTO obtenerPracticaPorId(
            Long id,
            String emailUsuarioAutenticado,
            boolean esProfesor);

    PracticaResponseDTO actualizarPractica(Long id, PracticaRequestDTO request, String emailUsuarioAutenticado);

    PracticaResponseDTO cambiarEstadoPractica(Long id, CambioEstadoRequestDTO request, String emailUsuarioAutenticado);

    void eliminarPractica(Long id, String emailUsuarioAutenticado);
}
