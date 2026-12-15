package pe.edu.unsaac.tupa.controladores;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import pe.edu.unsaac.tupa.dto.ActivoRequest;
import pe.edu.unsaac.tupa.dto.NombreDTO;
import pe.edu.unsaac.tupa.dto.NombreRequest;
import pe.edu.unsaac.tupa.dto.PersonalRequest;
import pe.edu.unsaac.tupa.dto.ProcedimientoDTO;
import pe.edu.unsaac.tupa.dto.ProcedimientoRequest;
import pe.edu.unsaac.tupa.dto.UsuarioDTO;
import pe.edu.unsaac.tupa.servicios.CatalogoServicio;
import pe.edu.unsaac.tupa.servicios.MantenimientoServicio;

/** Módulos de mantenimiento (solo administrador). */
@RestController
@RequestMapping("/api/mantenimiento")
public class MantenimientoController {

    private final MantenimientoServicio servicio;
    private final CatalogoServicio catalogo;

    public MantenimientoController(MantenimientoServicio servicio, CatalogoServicio catalogo) {
        this.servicio = servicio;
        this.catalogo = catalogo;
    }

    // Categorías
    @GetMapping("/categorias")
    public List<NombreDTO> categorias() { return catalogo.categorias(); }

    @PostMapping("/categorias")
    public NombreDTO crearCategoria(@RequestBody NombreRequest r) { return servicio.crearCategoria(r.nombre()); }

    @PutMapping("/categorias/{id}")
    public NombreDTO renombrarCategoria(@PathVariable Integer id, @RequestBody NombreRequest r) {
        return servicio.renombrarCategoria(id, r.nombre());
    }

    @DeleteMapping("/categorias/{id}")
    public void eliminarCategoria(@PathVariable Integer id) { servicio.eliminarCategoria(id); }

    // Oficinas
    @GetMapping("/oficinas")
    public List<NombreDTO> oficinas() { return catalogo.oficinas(); }

    @PostMapping("/oficinas")
    public NombreDTO crearOficina(@RequestBody NombreRequest r) { return servicio.crearOficina(r.nombre()); }

    @PutMapping("/oficinas/{id}")
    public NombreDTO renombrarOficina(@PathVariable Integer id, @RequestBody NombreRequest r) {
        return servicio.renombrarOficina(id, r.nombre());
    }

    @DeleteMapping("/oficinas/{id}")
    public void eliminarOficina(@PathVariable Integer id) { servicio.eliminarOficina(id); }

    // Procedimientos y requisitos
    @GetMapping("/procedimientos")
    public List<ProcedimientoDTO> procedimientos() { return servicio.listarProcedimientos(); }

    @PostMapping("/procedimientos")
    public ProcedimientoDTO crearProcedimiento(@RequestBody ProcedimientoRequest r) { return servicio.crearProcedimiento(r); }

    @PutMapping("/procedimientos/{id}")
    public ProcedimientoDTO actualizarProcedimiento(@PathVariable Integer id, @RequestBody ProcedimientoRequest r) {
        return servicio.actualizarProcedimiento(id, r);
    }

    @PutMapping("/procedimientos/{id}/activo")
    public ProcedimientoDTO activarProcedimiento(@PathVariable Integer id, @RequestBody ActivoRequest r) {
        return servicio.activarProcedimiento(id, r.activo());
    }

    // Personal
    @GetMapping("/personal")
    public List<UsuarioDTO> personal() { return servicio.listarPersonal(); }

    @PostMapping("/personal")
    public UsuarioDTO crearPersonal(@RequestBody PersonalRequest r) { return servicio.crearPersonal(r); }

    @PutMapping("/personal/{id}/activo")
    public UsuarioDTO activarPersonal(@PathVariable Integer id, @RequestBody ActivoRequest r, Authentication auth) {
        return servicio.activarPersonal(id, r.activo(), auth.getName());
    }
}
