package pe.edu.unsaac.tupa.controladores;

import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.unsaac.tupa.dto.CambioClaveRequest;
import pe.edu.unsaac.tupa.dto.LoginRequest;
import pe.edu.unsaac.tupa.dto.LoginRespuesta;
import pe.edu.unsaac.tupa.dto.RegistroRequest;
import pe.edu.unsaac.tupa.dto.UsuarioDTO;
import pe.edu.unsaac.tupa.servicios.AutenticacionServicio;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AutenticacionServicio servicio;

    public AuthController(AutenticacionServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/salud")
    public Map<String, String> salud() {
        return Map.of("estado", "ok");
    }

    @PostMapping("/auth/login")
    public LoginRespuesta login(@RequestBody LoginRequest request) {
        return servicio.login(request);
    }

    @PostMapping("/auth/registro")
    public LoginRespuesta registro(@RequestBody RegistroRequest request) {
        return servicio.registro(request);
    }

    /** Datos del usuario que inició sesión. */
    @GetMapping("/auth/yo")
    public UsuarioDTO yo(Authentication auth) {
        return servicio.perfil(auth.getName());
    }

    /** El usuario cambia su propia contraseña; debe indicar la actual. */
    @PutMapping("/auth/clave")
    public Map<String, String> cambiarClave(Authentication auth, @RequestBody CambioClaveRequest request) {
        servicio.cambiarClave(auth.getName(), request);
        return Map.of("estado", "ok");
    }
}
