package pe.edu.unsaac.tupa.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Carrera;

public interface CarreraRepositorio extends JpaRepository<Carrera, Integer> {
    List<Carrera> findByFacultadIdOrderByNombre(Integer facultadId);
}
