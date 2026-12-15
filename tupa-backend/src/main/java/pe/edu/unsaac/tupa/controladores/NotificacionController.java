package pe.edu.unsaac.tupa.controladores;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.unsaac.tupa.dto.NotificacionDTO;
import pe.edu.unsaac.tupa.servicios.NotificacionServicio;

@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionController {

    private final NotificacionServicio servicio;

    public NotificacionController(NotificacionServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<NotificacionDTO> listar(Authentication auth) {
        return servicio.listar(auth.getName());
    }

    @GetMapping("/no-leidas")
    public Map<String, Long> noLeidas(Authentication auth) {
        return Map.of("cantidad", servicio.noLeidas(auth.getName()));
    }

    @PutMapping("/leer-todas")
    public void leerTodas(Authentication auth) {
        servicio.marcarTodas(auth.getName());
    }

    @PutMapping("/{id}/leida")
    public void leida(@PathVariable Integer id, Authentication auth) {
        servicio.marcarLeida(id, auth.getName());
    }
}
