package cl.ipss.PracticaProfesional.repository;

import cl.ipss.PracticaProfesional.model.RegistroPractica;
import cl.ipss.PracticaProfesional.model.enums.EstadoPractica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegistroPracticaRepository extends JpaRepository<RegistroPractica, Long> {

    // Consultas para el perfil ESTUDIANTE (solo sus propias prácticas)
    @Query("SELECT p FROM RegistroPractica p " +
           "JOIN FETCH p.estudiante e " +
           "JOIN FETCH p.profesorSupervisor pr " +
           "JOIN FETCH p.empresa emp " +
           "JOIN FETCH p.jefeDirecto jd " +
           "WHERE e.email = :email")
    List<RegistroPractica> findByEstudianteEmail(@Param("email") String email);

    List<RegistroPractica> findByEstudianteId(Long estudianteId);

    // Consultas para el perfil PROFESOR (supervisión y seguimiento global)
    @Query("SELECT p FROM RegistroPractica p " +
           "JOIN FETCH p.estudiante e " +
           "JOIN FETCH p.profesorSupervisor pr " +
           "JOIN FETCH p.empresa emp " +
           "JOIN FETCH p.jefeDirecto jd")
    List<RegistroPractica> findAllConDetalles();

    @Query("SELECT p FROM RegistroPractica p " +
           "JOIN FETCH p.estudiante e " +
           "JOIN FETCH p.profesorSupervisor pr " +
           "JOIN FETCH p.empresa emp " +
           "JOIN FETCH p.jefeDirecto jd " +
           "WHERE p.id = :id")
    Optional<RegistroPractica> findByIdConDetalles(@Param("id") Long id);

    List<RegistroPractica> findByProfesorSupervisorId(Long profesorId);

    List<RegistroPractica> findByEstado(EstadoPractica estado);
}