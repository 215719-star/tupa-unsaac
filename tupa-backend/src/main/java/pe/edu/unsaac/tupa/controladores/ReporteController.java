package pe.edu.unsaac.tupa.controladores;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.unsaac.tupa.dto.ReporteDTO;
import pe.edu.unsaac.tupa.servicios.ReporteServicio;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteServicio servicio;

    public ReporteController(ReporteServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/resumen")
    public ReporteDTO resumen(Authentication auth) {
        return servicio.resumen(auth.getName());
    }

    @GetMapping("/tramites.csv")
    public ResponseEntity<byte[]> csv(Authentication auth) {
        byte[] datos = servicio.csv(auth.getName()).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tramites.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(datos);
    }
}
