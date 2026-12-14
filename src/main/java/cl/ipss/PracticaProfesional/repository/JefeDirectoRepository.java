package cl.ipss.PracticaProfesional.repository;

import cl.ipss.PracticaProfesional.model.JefeDirecto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JefeDirectoRepository extends JpaRepository<JefeDirecto, Long> {

    List<JefeDirecto> findByEmpresaId(Long empresaId);

    Optional<JefeDirecto> findByEmailAndEmpresaId(String email, Long empresaId);
}