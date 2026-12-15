package pe.edu.unsaac.tupa.repositorios;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Tramite;

public interface TramiteRepositorio extends JpaRepository<Tramite, Integer> {
    Optional<Tramite> findByCodigo(String codigo);
    List<Tramite> findByUsuarioIdOrderByIdDesc(Integer usuarioId);
    List<Tramite> findByProcedimientoOficinaIdOrderByIdDesc(Integer oficinaId);
    List<Tramite> findAllByOrderByIdDesc();
    boolean existsByProcedimientoId(Integer procedimientoId);
}
