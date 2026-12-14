package cl.ipss.PracticaProfesional.controller;

import cl.ipss.PracticaProfesional.dto.AuditoriaDTO;
import cl.ipss.PracticaProfesional.service.AuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST exclusivo para el perfil Profesor que expone las consultas
 * de auditoría en tiempo real (bitácora de cambios y revisiones históricas Hibernate Envers).
 */
@RestController
@RequestMapping("/api/auditoria")
@PreAuthorize("hasRole('PROFESOR')")
@RequiredArgsConstructor
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    @GetMapping
    public ResponseEntity<List<AuditoriaDTO.CambioHistorial>> listarHistorialGeneral() {
        return ResponseEntity.ok(auditoriaService.listarHistorialGeneral());
    }

    @GetMapping("/practicas/{practicaId}")
    public ResponseEntity<List<AuditoriaDTO.CambioHistorial>> listarHistorialPorPractica(
            @PathVariable Long practicaId) {
        return ResponseEntity.ok(auditoriaService.listarHistorialPorPractica(practicaId));
    }

    @GetMapping("/practicas/{practicaId}/revisiones")
    public ResponseEntity<List<AuditoriaDTO.RevisionEnvers>> listarRevisionesEnvers(
            @PathVariable Long practicaId) {
        return ResponseEntity.ok(auditoriaService.listarRevisionesPractica(practicaId));
    }
}
