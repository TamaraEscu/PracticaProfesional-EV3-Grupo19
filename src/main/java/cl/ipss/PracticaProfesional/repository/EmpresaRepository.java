package cl.ipss.PracticaProfesional.repository;

import cl.ipss.PracticaProfesional.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, Long> {

    Optional<Empresa> findByRutEmpresa(String rutEmpresa);

    boolean existsByRutEmpresa(String rutEmpresa);
}