package pe.edu.unsaac.tupa.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.unsaac.tupa.entidades.Notificacion;

public interface NotificacionRepositorio extends JpaRepository<Notificacion, Integer> {
    List<Notificacion> findByUsuarioIdOrderByIdDesc(Integer usuarioId);
    long countByUsuarioIdAndLeidaFalse(Integer usuarioId);
}
