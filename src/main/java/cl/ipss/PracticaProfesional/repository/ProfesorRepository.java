package cl.ipss.PracticaProfesional.repository;

import cl.ipss.PracticaProfesional.model.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProfesorRepository extends JpaRepository<Profesor, Long> {

    Optional<Profesor> findByRut(String rut);

    Optional<Profesor> findByEmail(String email);

    List<Profesor> findByDepartamentoIgnoreCase(String departamento);
}