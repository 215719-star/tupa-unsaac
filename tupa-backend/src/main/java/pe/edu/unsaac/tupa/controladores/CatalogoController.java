package pe.edu.unsaac.tupa.controladores;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.unsaac.tupa.dto.FacultadDTO;
import pe.edu.unsaac.tupa.dto.NombreDTO;
import pe.edu.unsaac.tupa.dto.ProcedimientoDTO;
import pe.edu.unsaac.tupa.servicios.CatalogoServicio;

/** Consulta pública del TUPA (RF-01 y RF-02). */
@RestController
@RequestMapping("/api")
public class CatalogoController {

    private final CatalogoServicio servicio;

    public CatalogoController(CatalogoServicio servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/procedimientos")
    public List<ProcedimientoDTO> procedimientos(@RequestParam(required = false) String q,
                                                 @RequestParam(required = false) Integer oficinaId) {
        return servicio.procedimientos(q, oficinaId);
    }

    @GetMapping("/procedimientos/{id}")
    public ProcedimientoDTO procedimiento(@PathVariable Integer id) {
        return servicio.procedimiento(id);
    }

    @GetMapping("/categorias")
    public List<NombreDTO> categorias() {
        return servicio.categorias();
    }

    @GetMapping("/oficinas")
    public List<NombreDTO> oficinas() {
        return servicio.oficinas();
    }

    @GetMapping("/facultades")
    public List<FacultadDTO> facultades() {
        return servicio.facultades();
    }
}
