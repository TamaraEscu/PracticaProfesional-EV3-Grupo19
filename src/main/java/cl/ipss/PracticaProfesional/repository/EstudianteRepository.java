package cl.ipss.PracticaProfesional.repository;

import cl.ipss.PracticaProfesional.model.Estudiante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {

    Optional<Estudiante> findByRut(String rut);

    Optional<Estudiante> findByEmail(String email);

    List<Estudiante> findByCarreraIgnoreCase(String carrera);
}