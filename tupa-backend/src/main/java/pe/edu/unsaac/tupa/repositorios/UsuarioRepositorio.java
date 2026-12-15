package pe.edu.unsaac.tupa.repositorios;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Usuario;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
    boolean existsByCorreoIgnoreCase(String correo);
    List<Usuario> findByRolInOrderByNombres(List<String> roles);
    List<Usuario> findByOficinaId(Integer oficinaId);
}
