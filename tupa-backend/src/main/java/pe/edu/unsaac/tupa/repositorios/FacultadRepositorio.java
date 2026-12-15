package pe.edu.unsaac.tupa.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Facultad;

public interface FacultadRepositorio extends JpaRepository<Facultad, Integer> {
    List<Facultad> findAllByOrderByNombre();
}
