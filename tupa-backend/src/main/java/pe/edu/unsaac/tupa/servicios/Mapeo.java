package pe.edu.unsaac.tupa.servicios;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import pe.edu.unsaac.tupa.dto.DocumentoDTO;
import pe.edu.unsaac.tupa.dto.HistorialDTO;
import pe.edu.unsaac.tupa.dto.NotificacionDTO;
import pe.edu.unsaac.tupa.dto.ProcedimientoDTO;
import pe.edu.unsaac.tupa.dto.RequisitoDTO;
import pe.edu.unsaac.tupa.dto.TramiteDTO;
import pe.edu.unsaac.tupa.dto.UsuarioDTO;
import pe.edu.unsaac.tupa.entidades.Documento;
import pe.edu.unsaac.tupa.entidades.Notificacion;
import pe.edu.unsaac.tupa.entidades.Procedimiento;
import pe.edu.unsaac.tupa.entidades.Tramite;
import pe.edu.unsaac.tupa.entidades.Usuario;

/** Convierte entidades en DTO. Se usa dentro de métodos @Transactional (las relaciones son LAZY). */
final class Mapeo {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Mapeo() { }

    static String fecha(LocalDateTime f) {
        return f == null ? "" : f.format(FORMATO);
    }

    static UsuarioDTO usuario(Usuario u) {
        return new UsuarioDTO(u.getId(), u.getCodigo(), u.getTipoDocumento(), u.getNombres(), u.getCorreo(),
                u.getTelefono(), u.getDireccion(),
                u.getFacultad() == null ? null : u.getFacultad().getId(),
                u.getFacultad() == null ? null : u.getFacultad().getNombre(),
                u.getCarrera() == null ? null : u.getCarrera().getId(),
                u.getCarrera() == null ? null : u.getCarrera().getNombre(),
                u.getRol(),
                u.getOficina() == null ? null : u.getOficina().getId(),
                u.getOficina() == null ? null : u.getOficina().getNombre(),
                u.isActivo());
    }

    static ProcedimientoDTO procedimiento(Procedimiento p) {
        List<RequisitoDTO> reqs = p.getRequisitos().stream()
                .map(r -> new RequisitoDTO(r.getId(), r.getDescripcion(), r.isObligatorio())).toList();
        return new ProcedimientoDTO(p.getId(), p.getCategoria().getId(), p.getCategoria().getNombre(),
                p.getOficina().getId(), p.getOficina().getNombre(), p.getNombre(), p.getCosto(),
                p.getPlazoDias(), p.isActivo(), reqs);
    }

    static DocumentoDTO documento(Documento d) {
        return new DocumentoDTO(d.getId(),
                d.getRequisito() == null ? null : d.getRequisito().getId(),
                nombreDocumento(d), d.getNombreArchivo(), d.getTamanoBytes(), d.getEstado(),
                d.getObservacion(), fecha(d.getSubidoEn()));
    }

    static String nombreDocumento(Documento d) {
        return d.getRequisito() == null ? d.getNombreArchivo() : d.getRequisito().getDescripcion();
    }

    static TramiteDTO tramite(Tramite t) {
        Usuario u = t.getUsuario();
        Procedimiento p = t.getProcedimiento();
        return new TramiteDTO(t.getId(), t.getCodigo(), p.getId(), p.getNombre(), p.getOficina().getNombre(),
                p.getCosto(), u.getNombres(), u.getCodigo(),
                u.getFacultad() == null ? "" : u.getFacultad().getNombre(),
                u.getCorreo(), u.getTelefono() == null ? "" : u.getTelefono(),
                t.getTipoDocumento(), t.getNumeroDocumento(), t.getAsunto(), t.getAclaracion(),
                t.getClavePago(), t.getEstado(), fecha(t.getFechaRegistro()),
                t.getDocumentos().stream().map(Mapeo::documento).toList(),
                t.getHistorial().stream().map(h -> new HistorialDTO(h.getEstado(), h.getDetalle(), fecha(h.getFecha()))).toList());
    }

    static NotificacionDTO notificacion(Notificacion n) {
        return new NotificacionDTO(n.getId(), n.getTramite() == null ? null : n.getTramite().getId(),
                n.getTramite() == null ? null : n.getTramite().getCodigo(), n.getMensaje(), n.isLeida(), fecha(n.getFecha()));
    }
}
