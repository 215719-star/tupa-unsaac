package pe.edu.unsaac.tupa.dto;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

/** Datos que llegan al registrar un trámite (formulario multipart): campos de texto y un archivo por requisito. */
public record NuevoTramite(
        Integer procedimientoId,
        String tipoDocumento,
        String numeroDocumento,
        String aclaracion,
        String clavePago,
        String telefono,
        String direccion,
        String correo,
        Integer facultadId,
        Integer carreraId,
        List<Integer> requisitoIds,
        List<MultipartFile> archivos) { }
