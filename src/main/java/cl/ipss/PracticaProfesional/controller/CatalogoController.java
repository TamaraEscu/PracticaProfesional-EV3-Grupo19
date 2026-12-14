package cl.ipss.PracticaProfesional.controller;

import cl.ipss.PracticaProfesional.dto.CatalogoDTO;
import cl.ipss.PracticaProfesional.service.CatalogoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST de catálogos de soporte para consultar profesores supervisores,
 * empresas, jefes directos y administrar nómina de estudiantes según rol.
 */
@RestController
@RequestMapping("/api/catalogos")
@RequiredArgsConstructor
public class CatalogoController {

    private final CatalogoService catalogoService;

    @GetMapping("/profesores")
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<List<CatalogoDTO.ProfesorResumen>> listarProfesores() {
        return ResponseEntity.ok(catalogoService.listarProfesores());
    }

    @GetMapping("/empresas")
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<List<CatalogoDTO.EmpresaResumen>> listarEmpresas() {
        return ResponseEntity.ok(catalogoService.listarEmpresas());
    }

    @GetMapping("/empresas/{empresaId}/jefes-directos")
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<List<CatalogoDTO.JefeDirectoResumen>> listarJefesPorEmpresa(
            @PathVariable Long empresaId) {
        return ResponseEntity.ok(catalogoService.listarJefesPorEmpresa(empresaId));
    }

    @GetMapping("/estudiantes")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<List<CatalogoDTO.EstudianteResumen>> listarEstudiantes() {
        return ResponseEntity.ok(catalogoService.listarEstudiantes());
    }

    @PostMapping("/estudiantes")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<CatalogoDTO.EstudianteResumen> registrarEstudiante(
            @Valid @RequestBody CatalogoDTO.NuevoEstudianteRequest request,
            Authentication authentication) {

        CatalogoDTO.EstudianteResumen creado = catalogoService.registrarEstudiante(
                request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @DeleteMapping("/estudiantes/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<Void> eliminarEstudiante(
            @PathVariable Long id,
            Authentication authentication) {

        catalogoService.eliminarEstudiante(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
