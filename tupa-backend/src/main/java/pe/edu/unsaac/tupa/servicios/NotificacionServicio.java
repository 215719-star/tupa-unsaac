package pe.edu.unsaac.tupa.servicios;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.unsaac.tupa.dto.NotificacionDTO;
import pe.edu.unsaac.tupa.entidades.Notificacion;
import pe.edu.unsaac.tupa.entidades.Usuario;
import pe.edu.unsaac.tupa.excepciones.CredencialesException;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.repositorios.NotificacionRepositorio;
import pe.edu.unsaac.tupa.repositorios.UsuarioRepositorio;

/** RF-07 y RF-17: cada usuario ve solo sus notificaciones. */
@Service
public class NotificacionServicio {

    private final NotificacionRepositorio notificaciones;
    private final UsuarioRepositorio usuarios;

    public NotificacionServicio(NotificacionRepositorio notificaciones, UsuarioRepositorio usuarios) {
        this.notificaciones = notificaciones;
        this.usuarios = usuarios;
    }

    private Usuario usuario(String codigo) {
        return usuarios.findByCodigo(codigo).orElseThrow(CredencialesException::new);
    }

    @Transactional(readOnly = true)
    public List<NotificacionDTO> listar(String codigo) {
        return notificaciones.findByUsuarioIdOrderByIdDesc(usuario(codigo).getId()).stream().map(Mapeo::notificacion).toList();
    }

    @Transactional(readOnly = true)
    public long noLeidas(String codigo) {
        return notificaciones.countByUsuarioIdAndLeidaFalse(usuario(codigo).getId());
    }

    @Transactional
    public void marcarLeida(Integer id, String codigo) {
        Notificacion n = notificaciones.findById(id).orElseThrow(() -> new NoEncontradoException("Notificación no encontrada"));
        if (!n.getUsuario().getId().equals(usuario(codigo).getId())) throw new NoEncontradoException("Notificación no encontrada");
        n.setLeida(true);
    }

    @Transactional
    public void marcarTodas(String codigo) {
        notificaciones.findByUsuarioIdOrderByIdDesc(usuario(codigo).getId()).forEach(n -> n.setLeida(true));
    }
}
