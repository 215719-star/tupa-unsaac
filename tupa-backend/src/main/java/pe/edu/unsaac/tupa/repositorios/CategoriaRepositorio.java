package pe.edu.unsaac.tupa.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Categoria;

public interface CategoriaRepositorio extends JpaRepository<Categoria, Integer> {
    List<Categoria> findAllByOrderByNombre();
    boolean existsByNombreIgnoreCase(String nombre);
}
