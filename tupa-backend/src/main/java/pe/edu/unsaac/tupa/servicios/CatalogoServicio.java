package pe.edu.unsaac.tupa.servicios;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.edu.unsaac.tupa.dto.CarreraDTO;
import pe.edu.unsaac.tupa.dto.FacultadDTO;
import pe.edu.unsaac.tupa.dto.NombreDTO;
import pe.edu.unsaac.tupa.dto.ProcedimientoDTO;
import pe.edu.unsaac.tupa.excepciones.NoEncontradoException;
import pe.edu.unsaac.tupa.repositorios.CarreraRepositorio;
import pe.edu.unsaac.tupa.repositorios.CategoriaRepositorio;
import pe.edu.unsaac.tupa.repositorios.FacultadRepositorio;
import pe.edu.unsaac.tupa.repositorios.OficinaRepositorio;
import pe.edu.unsaac.tupa.repositorios.ProcedimientoRepositorio;

/** Consulta pública del TUPA: procedimientos, categorías, oficinas, facultades y carreras. */
@Service
public class CatalogoServicio {

    private final ProcedimientoRepositorio procedimientos;
    private final CategoriaRepositorio categorias;
    private final OficinaRepositorio oficinas;
    private final FacultadRepositorio facultades;
    private final CarreraRepositorio carreras;

    public CatalogoServicio(ProcedimientoRepositorio procedimientos, CategoriaRepositorio categorias,
                            OficinaRepositorio oficinas, FacultadRepositorio facultades, CarreraRepositorio carreras) {
        this.procedimientos = procedimientos;
        this.categorias = categorias;
        this.oficinas = oficinas;
        this.facultades = facultades;
        this.carreras = carreras;
    }

    /** RF-01: busca por nombre y filtra por oficina. Solo devuelve los procedimientos activos. */
    @Transactional(readOnly = true)
    public List<ProcedimientoDTO> procedimientos(String texto, Integer oficinaId) {
        String q = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
        return procedimientos.findByActivoTrueOrderByNombre().stream()
                .filter(p -> q.isEmpty() || p.getNombre().toLowerCase(Locale.ROOT).contains(q))
                .filter(p -> oficinaId == null || p.getOficina().getId().equals(oficinaId))
                .map(Mapeo::procedimiento)
                .toList();
    }

    /** RF-02: requisitos, costo y plazo de un procedimiento. */
    @Transactional(readOnly = true)
    public ProcedimientoDTO procedimiento(Integer id) {
        return procedimientos.findById(id).map(Mapeo::procedimiento)
                .orElseThrow(() -> new NoEncontradoException("Procedimiento no encontrado"));
    }

    @Transactional(readOnly = true)
    public List<NombreDTO> categorias() {
        return categorias.findAllByOrderByNombre().stream().map(c -> new NombreDTO(c.getId(), c.getNombre())).toList();
    }

    @Transactional(readOnly = true)
    public List<NombreDTO> oficinas() {
        return oficinas.findAllByOrderByNombre().stream().map(o -> new NombreDTO(o.getId(), o.getNombre())).toList();
    }

    @Transactional(readOnly = true)
    public List<FacultadDTO> facultades() {
        return facultades.findAllByOrderByNombre().stream()
                .map(f -> new FacultadDTO(f.getId(), f.getNombre(),
                        carreras.findByFacultadIdOrderByNombre(f.getId()).stream()
                                .map(c -> new CarreraDTO(c.getId(), c.getNombre())).toList()))
                .toList();
    }
}
