package cl.ipss.PracticaProfesional.controller;

import cl.ipss.PracticaProfesional.dto.CambioEstadoRequestDTO;
import cl.ipss.PracticaProfesional.dto.PracticaRequestDTO;
import cl.ipss.PracticaProfesional.dto.PracticaResponseDTO;
import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import cl.ipss.PracticaProfesional.service.PracticaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST principal para las operaciones CRUD de prácticas profesionales,
 * aplicando autorización diferenciada entre los perfiles Estudiante y Profesor.
 */
@RestController
@RequestMapping("/api/practicas")
@RequiredArgsConstructor
public class PracticaController {

    private final PracticaService practicaService;

    /**
     * Registra una nueva práctica profesional (Estudiantes para sí mismos; Profesores para cualquier estudiante).
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<PracticaResponseDTO> crearPractica(
            @Valid @RequestBody PracticaRequestDTO request,
            Authentication authentication) {

        boolean esProfesor = tieneRolProfesor(authentication);
        PracticaResponseDTO creada = practicaService.crearPractica(
                request, authentication.getName(), esProfesor);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Lista prácticas registradas (Estudiante ve solo las suyas; Profesor accede a todas y puede filtrar).
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<List<PracticaResponseDTO>> listarPracticas(
            @RequestParam(required = false) EstadoPractica estado,
            @RequestParam(required = false) Long estudianteId,
            Authentication authentication) {

        boolean esProfesor = tieneRolProfesor(authentication);
        List<PracticaResponseDTO> lista = practicaService.listarPracticasPorPerfil(
                authentication.getName(), esProfesor, estado, estudianteId);
        return ResponseEntity.ok(lista);
    }

    /**
     * Consulta el detalle de una práctica por identificador verificando permisos de pertenencia.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<PracticaResponseDTO> obtenerPorId(
            @PathVariable Long id,
            Authentication authentication) {

        boolean esProfesor = tieneRolProfesor(authentication);
        PracticaResponseDTO detalle = practicaService.obtenerPracticaPorId(
                id, authentication.getName(), esProfesor);
        return ResponseEntity.ok(detalle);
    }

    /**
     * Actualiza integralmente un registro de práctica existente (exclusivo perfil Profesor).
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<PracticaResponseDTO> actualizarPractica(
            @PathVariable Long id,
            @Valid @RequestBody PracticaRequestDTO request,
            Authentication authentication) {

        PracticaResponseDTO actualizada = practicaService.actualizarPractica(
                id, request, authentication.getName());
        return ResponseEntity.ok(actualizada);
    }

    /**
     * Actualiza el estado de seguimiento de una práctica profesional (exclusivo perfil Profesor).
     */
    @PatchMapping("/{id}/estado")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<PracticaResponseDTO> cambiarEstado(
            @PathVariable Long id,
            @Valid @RequestBody CambioEstadoRequestDTO request,
            Authentication authentication) {

        PracticaResponseDTO actualizada = practicaService.cambiarEstadoPractica(
                id, request, authentication.getName());
        return ResponseEntity.ok(actualizada);
    }

    /**
     * Elimina un registro de práctica conservando su traza histórica en auditoría (exclusivo perfil Profesor).
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<Void> eliminarPractica(
            @PathVariable Long id,
            Authentication authentication) {

        practicaService.eliminarPractica(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    private boolean tieneRolProfesor(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(auth -> "ROLE_PROFESOR".equals(auth.getAuthority()));
    }
}
