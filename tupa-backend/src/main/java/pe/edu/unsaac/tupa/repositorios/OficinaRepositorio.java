package pe.edu.unsaac.tupa.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Oficina;

public interface OficinaRepositorio extends JpaRepository<Oficina, Integer> {
    List<Oficina> findAllByOrderByNombre();
    boolean existsByNombreIgnoreCase(String nombre);
}
