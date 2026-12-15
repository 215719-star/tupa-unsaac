package pe.edu.unsaac.tupa.controladores;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.unsaac.tupa.dto.ArchivoDescarga;
import pe.edu.unsaac.tupa.dto.EstadoRequest;
import pe.edu.unsaac.tupa.dto.NuevoTramite;
import pe.edu.unsaac.tupa.dto.ObservarRequest;
import pe.edu.unsaac.tupa.dto.TramiteDTO;
import pe.edu.unsaac.tupa.servicios.ArchivoServicio;
import pe.edu.unsaac.tupa.servicios.TramiteServicio;

@RestController
@RequestMapping("/api")
public class TramiteController {

    private final TramiteServicio servicio;

    public TramiteController(TramiteServicio servicio) {
        this.servicio = servicio;
    }

    /** RF-03: registra un trámite. Llega como formulario multipart: campos de texto y un archivo por requisito. */
    @PostMapping(value = "/tramites", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TramiteDTO registrar(Authentication auth,
            @RequestParam Integer procedimientoId,
            @RequestParam(required = false) String tipoDocumento,
            @RequestParam(required = false) String numeroDocumento,
            @RequestParam(required = false) String aclaracion,
            @RequestParam(required = false) String clavePago,
            @RequestParam(required = false) String telefono,
            @RequestParam(required = false) String direccion,
            @RequestParam(required = false) String correo,
            @RequestParam(required = false) Integer facultadId,
            @RequestParam(required = false) Integer carreraId,
            @RequestParam(required = false) List<Integer> requisitoIds,
            @RequestParam(required = false) List<MultipartFile> archivos) {
        NuevoTramite n = new NuevoTramite(procedimientoId, tipoDocumento, numeroDocumento, aclaracion, clavePago,
                telefono, direccion, correo, facultadId, carreraId, requisitoIds, archivos);
        return servicio.registrar(auth.getName(), n);
    }

    @GetMapping("/tramites/mis")
    public List<TramiteDTO> mis(Authentication auth) {
        return servicio.mis(auth.getName());
    }

    @GetMapping("/tramites/seguimiento/{codigo}")
    public TramiteDTO seguimiento(@PathVariable String codigo, Authentication auth) {
        return servicio.seguimiento(codigo, auth.getName());
    }

    @GetMapping("/bandeja")
    public List<TramiteDTO> bandeja(@RequestParam(required = false) String estado, Authentication auth) {
        return servicio.bandeja(auth.getName(), estado);
    }

    @PutMapping("/tramites/{id}/estado")
    public TramiteDTO estado(@PathVariable Integer id, @RequestBody EstadoRequest r, Authentication auth) {
        return servicio.cambiarEstado(id, r.estado(), auth.getName());
    }

    @PutMapping("/documentos/{id}/validar")
    public TramiteDTO validar(@PathVariable Integer id, Authentication auth) {
        return servicio.validarDocumento(id, auth.getName());
    }

    @PutMapping("/documentos/{id}/observar")
    public TramiteDTO observar(@PathVariable Integer id, @RequestBody ObservarRequest r, Authentication auth) {
        return servicio.observarDocumento(id, r.motivo(), auth.getName());
    }

    @PostMapping(value = "/documentos/{id}/subsanar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public TramiteDTO subsanar(@PathVariable Integer id, @RequestParam("archivo") MultipartFile archivo, Authentication auth) {
        return servicio.subsanar(id, archivo, auth.getName());
    }

    @GetMapping("/documentos/{id}/archivo")
    public ResponseEntity<byte[]> archivo(@PathVariable Integer id, Authentication auth) {
        ArchivoDescarga a = servicio.archivo(id, auth.getName());
        String tipo = switch (ArchivoServicio.extension(a.nombre())) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            default -> "application/octet-stream";
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + a.nombre() + "\"")
                .contentType(MediaType.parseMediaType(tipo))
                .body(a.datos());
    }
}
