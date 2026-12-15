package pe.edu.unsaac.tupa.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Procedimiento;

public interface ProcedimientoRepositorio extends JpaRepository<Procedimiento, Integer> {
    List<Procedimiento> findAllByOrderByNombre();
    List<Procedimiento> findByActivoTrueOrderByNombre();
    boolean existsByCategoriaIdAndNombreIgnoreCase(Integer categoriaId, String nombre);
    boolean existsByCategoriaId(Integer categoriaId);
    boolean existsByOficinaId(Integer oficinaId);
}
